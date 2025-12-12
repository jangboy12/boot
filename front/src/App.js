import React, { useEffect, useState } from "react";
import "./App.css";

const API_BASE = "http://localhost:8080";

function decodeHtml(text = "") {
  const txt = document.createElement("textarea");
  txt.innerHTML = text;
  return txt.value;
}

function stripHtml(text = "") {
  const noTag = text.replace(/<[^>]+>/g, "");
  return decodeHtml(noTag);
}

function parseVerification(raw) {
  try {
    if (typeof raw === "string") {
      const cleaned = raw
          .replace(/```json/g, "")
          .replace(/```/g, "")
          .trim();
      return JSON.parse(cleaned);
    }
    if (typeof raw === "object" && raw !== null) return raw;
    return null;
  } catch {
    return null;
  }
}

function App() {
  /* ================= 상태 ================= */
  const categories = ["전체", "정치", "경제", "사회", "스포츠", "IT/과학", "엔터"];

  const [news, setNews] = useState([]);
  const [category, setCategory] = useState("전체");
  const [keyword, setKeyword] = useState("");
  const [title, setTitle] = useState("주요 뉴스 (최신)");

  // 최근 본 뉴스
  const [recent, setRecent] = useState([]);

  // AI 분석
  const [open, setOpen] = useState(false);
  const [mode, setMode] = useState(null); // summary | verify
  const [summary, setSummary] = useState("");
  const [verification, setVerification] = useState(null);
  const [loadingAnalyze, setLoadingAnalyze] = useState(false);
  const [selectedTitle, setSelectedTitle] = useState("");

  useEffect(() => {
    const saved = JSON.parse(localStorage.getItem("recentNews") || "[]");
    setRecent(saved);
  }, []);

  function addRecentNews(item) {
    setRecent(prev => {
      const filtered = prev.filter(n => n.link !== item.link);

      const updated = [
        {
          title: stripHtml(item.title),
          description: stripHtml(item.description),
          link: item.link
        },
        ...filtered
      ].slice(0, 5);

      localStorage.setItem("recentNews", JSON.stringify(updated));
      return updated;
    });
  }

  async function loadNews(cat = "전체", q = "") {
    let url = "";

    if (cat === "전체") {
      url = q
          ? `${API_BASE}/news?q=${encodeURIComponent(q)}`
          : `${API_BASE}/news/list`;
      setTitle("주요 뉴스 (최신)");
    } else {
      url = `${API_BASE}/news/themes?category=${encodeURIComponent(cat)}`;
      if (q) url += `&q=${encodeURIComponent(q)}`;
      setTitle(`${cat} 뉴스`);
    }

    const res = await fetch(url);
    const data = await res.json();

    setNews(data.items || data.news?.items || []);
    setCategory(cat);
  }

  function handleSearch(e) {
    e.preventDefault();
    loadNews(category, keyword);
  }

  async function analyzeNews(content, nextMode) {
    try {
      setMode(nextMode);
      setOpen(true);
      setLoadingAnalyze(true);

      setSelectedTitle(content.split("\n")[0]);
      setSummary("");
      setVerification(null);

      const res = await fetch(
          `${API_BASE}/news/analyze?q=${encodeURIComponent(content)}`
      );
      const data = await res.json();

      if (nextMode === "summary") setSummary(data.summary);
      if (nextMode === "verify")
        setVerification(parseVerification(data.verification));
    } catch {
      alert("AI 분석 실패");
      setOpen(false);
    } finally {
      setLoadingAnalyze(false);
    }
  }

  useEffect(() => {
    loadNews("전체");
  }, []);

  return (
      <div className="app">
        {/* ===== HEADER ===== */}
        <header className="top-bar">
          <div className="logo">뉴스 데모</div>
          <form className="search-box" onSubmit={handleSearch}>
            <input
                placeholder="제목 검색"
                value={keyword}
                onChange={e => setKeyword(e.target.value)}
            />
            <button type="submit">검색</button>
          </form>
        </header>

        <nav className="nav-tabs">
          {categories.map(c => (
              <button
                  key={c}
                  className={category === c ? "tab active" : "tab"}
                  onClick={() => loadNews(c, keyword)}
              >
                {c}
              </button>
          ))}
        </nav>

        <main className="layout">
          <section className="main-column">
            <h2>{title}</h2>

            {news.map((item, idx) => {
              const cleanTitle = stripHtml(item.title);
              const cleanDesc = stripHtml(item.description);
              const content = `${cleanTitle}\n${cleanDesc}`;

              return (
                  <article key={idx} className="news-card">
                    <a
                        href={item.link}
                        target="_blank"
                        rel="noreferrer"
                        onClick={() => addRecentNews(item)}
                    >
                      <h3>{cleanTitle}</h3>
                    </a>

                    <p>{cleanDesc}</p>
                    <div className="meta">{item.pubDate}</div>

                    <div className="actions">
                      <button onClick={() => analyzeNews(content, "summary")}>
                        📝 요약
                      </button>
                      <button onClick={() => analyzeNews(content, "verify")}>
                        🔍 진위성
                      </button>
                    </div>
                  </article>
              );
            })}
          </section>

          <aside className="side-column">
            <h3>🕒 최근 본 뉴스</h3>

            {recent.length === 0 && (
                <p className="empty">아직 본 뉴스가 없습니다.</p>
            )}

            {recent.map((item, idx) => {
              const content = `${item.title}\n${item.description}`;

              return (
                  <div key={idx} className="recent-card">
                    <a
                        href={item.link}
                        target="_blank"
                        rel="noreferrer"
                        className="recent-link"
                    >
                      <h4 className="recent-title">{item.title}</h4>
                    </a>

                    <div className="recent-actions">
                      <button
                          onClick={() => analyzeNews(content, "summary")}
                          className="mini-btn"
                      >
                        📝 요약
                      </button>
                      <button
                          onClick={() => analyzeNews(content, "verify")}
                          className="mini-btn"
                      >
                        🔍 진위성
                      </button>
                    </div>
                  </div>
              );
            })}

          </aside>
        </main>

        {open && (
            <div className="overlay" onClick={() => setOpen(false)}>
              <div className="panel" onClick={e => e.stopPropagation()}>
                <div className="panel-header">
                  <h3>🧠 AI 분석</h3>
                  <button onClick={() => setOpen(false)}>✕</button>
                </div>

                <p className="panel-title">{selectedTitle}</p>

                {loadingAnalyze && <p>분석 중...</p>}

                {!loadingAnalyze && (
                    <>
                      {mode === "summary" && (
                          <>
                            <h4>📌 요약</h4>
                            <p>{summary}</p>
                          </>
                      )}

                      {mode === "verify" && (
                          <>
                            <h4>🔎 진위성 판단</h4>

                            {!verification && (
                                <p style={{ color: "crimson" }}>
                                  진위성 분석 결과가 없습니다.
                                </p>
                            )}

                            {verification && (
                                <>
                                  <p>
                                    신뢰도:{" "}
                                    <strong
                                        style={{
                                          color:
                                              verification.truthPercent >= 80
                                                  ? "green"
                                                  : verification.truthPercent >= 50
                                                      ? "orange"
                                                      : "red"
                                        }}
                                    >
                                      {verification.truthPercent}%
                                    </strong>
                                  </p>
                                  <p>{verification.reason}</p>
                                </>
                            )}
                          </>
                      )}
                    </>
                )}
              </div>
            </div>
        )}
      </div>
  );
}

export default App;
