/* ============================================================
   edumng 프로토타입 공통 JS
   - 샘플 데이터 (강좌·수강생·통계)
   - 화면 전환 헬퍼
   - localStorage 유틸
   - Web Components (StatusBadge, AttendanceCell)
   ============================================================ */

// ── 샘플 데이터 ─────────────────────────────────────────────
const SAMPLE = {
  instructor: {
    name: "이해경",
    nick: "YET",
    email: "yet@example.com",
    initial: "이",
  },
  courses: [
    {
      id: "c5",
      title: "AI 자동화 기초 5기",
      sessions: 4,
      durationHr: 1.5,
      price: 79000,
      capacity: 20,
      enrolled: 12,
      paid: 8,
      pending: 4,
      cancelled: 0,
      status: "open",  // open | progress | done
      dDay: 12,
      startDate: "2026-06-01",
    },
    {
      id: "c4",
      title: "ChatGPT 활용 4기",
      sessions: 4,
      durationHr: 1.5,
      price: 79000,
      capacity: 20,
      enrolled: 20,
      paid: 20,
      attendanceRate: 91,
      currentSession: 3,
      status: "progress",
    },
    {
      id: "c3",
      title: "AI 자동화 기초 4기",
      sessions: 4,
      capacity: 20,
      completed: 18,
      completionRate: 90,
      reviews: 12,
      repurchaseEst: 5,
      status: "done",
    },
  ],
  students: [
    {
      id: "s1", name: "김OO", email: "kim@example.com", phone: "010-1234-1234",
      avatar: "김", status: "completed", currentCourse: "AI 자동화 기초 5기",
      paidCourse: "AI 자동화 기초 5기", paidAt: "2026-05-10", attendance: [1,1,1,1],
      lastCompletedCourse: "AI 자동화 기초 4기", lastAttRate: 100, hasReview: true,
      discordId: "kimAA#1234",
    },
    {
      id: "s2", name: "이OO", email: "lee@example.com", phone: "010-2222-3333",
      avatar: "이", status: "progress", currentCourse: "ChatGPT 활용 4기",
      attendance: [1, 1, 0], absentCount: 1,
    },
    {
      id: "s3", name: "박OO", email: "park@example.com", phone: "010-5555-6666",
      avatar: "박", status: "refund", currentCourse: "AI 자동화 기초 5기",
      refundDayLeft: 7,
    },
    {
      id: "s4", name: "최OO", email: "choi@example.com", phone: "010-7777-8888",
      avatar: "최", status: "pending-payment", currentCourse: "AI 자동화 기초 5기",
      paymentMatchHint: "예금주 \"최OO\" / 금액 79,000원 / 신청 3시간 전 일치",
    },
  ],
  pendingPayments: [
    { id: "p1", name: "김OO", amount: 79000, payerName: "김OO세무", mismatch: true, ago: "3시간 전" },
    { id: "p2", name: "이OO", amount: 79000, payerName: "이OO", mismatch: false, ago: "1시간 전" },
    { id: "p3", name: "박OO", amount: 79000, payerName: "박OO", mismatch: false, ago: "30분 전" },
    { id: "p4", name: "최OO", amount: 79000, payerName: "최OO", mismatch: false, ago: "10분 전" },
  ],
  events: [
    { time: "14:32", label: "김OO 입금 매칭 성공", type: "success" },
    { time: "14:28", label: "이OO 신청 접수", type: "info" },
    { time: "14:15", label: "디스코드 초대 발송 (2건)", type: "info" },
    { time: "13:50", label: "AI 자동화 기초 4기 후기 1건 등록", type: "info" },
  ],
  stats: {
    revenue: 6320000, students: 87, repurchase: 28,
    referralCount: 5, referralReward: 100000,
  },
  cohort: [
    { gen: "1기", ltv: 65000, repurchase: 0 },
    { gen: "2기", ltv: 58000, repurchase: 0 },
    { gen: "3기", ltv: 79000, repurchase: 3 },
    { gen: "4기", ltv: 32000, repurchase: 0, inProgress: true },
  ],
  channels: [
    { name: "인스타", rate: 32 },
    { name: "LinkedIn", rate: 22 },
    { name: "YouTube", rate: 18 },
    { name: "티스토리", rate: 12 },
    { name: "이메일", rate: 10 },
    { name: "디스코드", rate: 6 },
  ],
  incidents: [
    { label: "발송 실패 (DLQ 처리됨)", count: 1, level: "warning" },
    { label: "디스코드 초대 누락", count: 0, level: "success" },
    { label: "입금 매칭 오류", count: 0, level: "success" },
  ],
};

// ── 화면 네비게이션 헬퍼 ───────────────────────────────────
function nav(path) {
  window.location.href = path;
}

function back() {
  if (history.length > 1) history.back();
  else nav("01-home.html");
}

// ── localStorage 유틸 ─────────────────────────────────────
const Store = {
  get(k, def = null) {
    try { return JSON.parse(localStorage.getItem("edumng:" + k)) ?? def; }
    catch { return def; }
  },
  set(k, v) {
    try { localStorage.setItem("edumng:" + k, JSON.stringify(v)); } catch {}
  },
  remove(k) { localStorage.removeItem("edumng:" + k); },
};

// ── Toast ─────────────────────────────────────────────────
function toast(msg, ms = 3000) {
  let el = document.querySelector(".toast");
  if (!el) {
    el = document.createElement("div");
    el.className = "toast";
    document.body.appendChild(el);
  }
  el.textContent = msg;
  el.classList.add("show");
  clearTimeout(toast._t);
  toast._t = setTimeout(() => el.classList.remove("show"), ms);
}

// ── Number Counter Animation ──────────────────────────────
function animateNumber(el, target, durMs = 1000) {
  const start = 0;
  const startTime = performance.now();
  const step = (now) => {
    const p = Math.min(1, (now - startTime) / durMs);
    const v = Math.floor(start + (target - start) * p);
    el.textContent = v.toLocaleString();
    if (p < 1) requestAnimationFrame(step);
    else el.textContent = target.toLocaleString();
  };
  requestAnimationFrame(step);
}

// ── 공통 UI 빌더 (간소화 — innerHTML 기반) ─────────────────
function renderHeader(opts = {}) {
  const title = opts.brand || "edumng";
  return `
    <header class="top-header" role="banner">
      <a href="01-home.html" class="brand" aria-label="홈으로 이동">${title}</a>
      <div class="header-actions">
        <button class="icon-btn" aria-label="검색">🔍</button>
        <button class="icon-btn" aria-label="알림"><span aria-hidden="true">🔔</span><span class="badge-dot" aria-hidden="true"></span></button>
        <button class="icon-btn" aria-label="강사 메뉴"><span class="avatar">${SAMPLE.instructor.initial}</span></button>
      </div>
    </header>
  `;
}

function renderBottomTabs(active = "home") {
  const tabs = [
    { id: "home", label: "홈", ic: "🏠", path: "01-home.html" },
    { id: "courses", label: "강의", ic: "📖", path: "02-course-list.html" },
    { id: "students", label: "수강생", ic: "👥", path: "05-student-list.html" },
    { id: "stats", label: "통계", ic: "📊", path: "08-stats.html" },
    { id: "my", label: "마이", ic: "👤", path: "11-my.html" },
  ];
  return `
    <nav class="bottom-tabs" role="navigation" aria-label="주 메뉴">
      ${tabs.map(t => `
        <a class="tab ${t.id === active ? "active" : ""}" href="${t.path}" aria-label="${t.label}" aria-current="${t.id === active ? "page" : "false"}">
          <span class="ic" aria-hidden="true">${t.ic}</span>
          <span>${t.label}</span>
        </a>
      `).join("")}
    </nav>
  `;
}

function renderStatusBadge(status) {
  const map = {
    open: { cls: "badge-success", label: "🟢 모집중" },
    progress: { cls: "badge-info", label: "🔵 진행중" },
    done: { cls: "badge-neutral", label: "⚪ 종료" },
    pending: { cls: "badge-warning", label: "🟡 대기" },
    paid: { cls: "badge-success", label: "🟢 입금완료" },
    refund: { cls: "badge-error", label: "🔴 환불진행" },
    completed: { cls: "badge-success", label: "🟢 수료" },
    "pending-payment": { cls: "badge-warning", label: "🟡 입금대기" },
  };
  const s = map[status] || { cls: "badge-neutral", label: status };
  return `<span class="badge ${s.cls}">${s.label}</span>`;
}

function renderAttendanceCell(state, idx) {
  const map = {
    1: { cls: "att-present", sym: "🟢", label: "출석" },
    0: { cls: "att-absent", sym: "🔴", label: "결석" },
    2: { cls: "att-late", sym: "🟡", label: "지각" },
    null: { cls: "att-upcoming", sym: "⚪", label: "예정" },
  };
  const s = map[state] ?? map[null];
  return `
    <div class="att-cell ${s.cls}" role="img" aria-label="${idx}회차 ${s.label}">
      <span class="symbol" aria-hidden="true">${s.sym}</span>
      ${idx}회차<br>${s.label}
    </div>
  `;
}

// ── 페이지 마운트 헬퍼 ────────────────────────────────────
function mountShell(opts = {}) {
  const root = document.getElementById("app");
  if (!root) return;
  const header = opts.publicPage ? "" : renderHeader();
  const tabs = opts.publicPage || opts.hideTabs ? "" : renderBottomTabs(opts.activeTab);
  root.classList.add("app");
  root.insertAdjacentHTML("afterbegin", header);
  root.insertAdjacentHTML("beforeend", tabs);
}

// ── Swipe to confirm (간소화) ─────────────────────────────
function attachSwipeConfirm(el, onConfirm) {
  let startX = 0, currentX = 0, threshold = 80;
  el.addEventListener("touchstart", e => { startX = e.touches[0].clientX; }, { passive: true });
  el.addEventListener("touchmove", e => {
    currentX = e.touches[0].clientX - startX;
    if (currentX > 0) el.style.transform = `translateX(${Math.min(currentX, 120)}px)`;
  }, { passive: true });
  el.addEventListener("touchend", () => {
    if (currentX > threshold) {
      el.style.transform = "translateX(120px)";
      el.style.background = "var(--color-success-soft)";
      setTimeout(() => onConfirm(), 200);
    } else {
      el.style.transform = "";
    }
    currentX = 0;
  });
  // 데스크톱: 클릭으로도 작동
  el.addEventListener("dblclick", () => onConfirm());
}

// ── DOM 준비 ──────────────────────────────────────────────
document.addEventListener("DOMContentLoaded", () => {
  // 페이지별 마운트 함수 자동 호출
  if (typeof onReady === "function") onReady();
});
