/* ==========================================================================
   WATERSYS — Thư viện hiệu ứng & tiện ích giao diện (chỉ phục vụ hiển thị)
   Không phụ thuộc thư viện ngoài; dùng Bootstrap 5 (nếu có) cho modal/tooltip.

    1. Tiện ích chung, định dạng số kiểu Việt Nam
    2. Ảnh đại diện chữ cái + đánh dấu menu đang mở
    3. Khung ứng dụng: thu gọn sidebar, topbar khi cuộn, đồng hồ, lời chào
    4. Hiệu ứng: gợn sóng khi bấm, ánh sáng theo chuột, xuất hiện khi cuộn
    5. Số đếm động, đồng hồ mực nước, thanh tỉ lệ, vòng tròn %
    6. Toast thông báo + hộp thoại xác nhận dùng chung
    7. Lọc theo tab + tìm kiếm tức thì (không phân biệt dấu)
    8. Biểu mẫu: hiện mật khẩu, độ mạnh, đếm ký tự, chip gợi ý, nút đang xử lý
    9. Sao chép, nút lên đầu trang, thanh tiến trình chuyển trang
   10. Biểu đồ cột SVG (tooltip, bảng dữ liệu, co giãn theo khung)
   ========================================================================== */
(function () {
    'use strict';

    /* ------------------------------------------------------------------
       1. TIỆN ÍCH CHUNG
       ------------------------------------------------------------------ */
    const doc = document;
    const root = doc.documentElement;
    const WS = (window.WS = window.WS || {});
    const reduceMotion = !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    const hasBS = () => typeof window.bootstrap !== 'undefined';

    const $ = (s, c) => (c || doc).querySelector(s);
    const $$ = (s, c) => Array.prototype.slice.call((c || doc).querySelectorAll(s));

    const fmtCache = {};
    function fmt(n, maxDec) {
        const d = maxDec || 0;
        if (!fmtCache[d]) fmtCache[d] = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: d, minimumFractionDigits: 0 });
        return fmtCache[d].format(n);
    }
    function compact(v) {
        const a = Math.abs(v);
        const short = (x) => (x >= 100 ? fmt(Math.round(x)) : fmt(x, 1));
        if (a >= 1e9) return short(v / 1e9) + ' tỷ';
        if (a >= 1e6) return short(v / 1e6) + ' tr';
        if (a >= 1e3) return short(v / 1e3) + 'k';
        return fmt(v, 1);
    }
    function formatBy(kind, v) {
        if (kind === 'money') return fmt(Math.round(v)) + ' đ';
        if (kind === 'm3') return fmt(v, 1) + ' m³';
        return fmt(v, 1);
    }
    function normalize(str) {
        return (str || '').toString().toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/đ/g, 'd').trim();
    }
    function escapeHtml(s) {
        return String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    }
    function num(v) {
        const n = parseFloat(String(v == null ? '' : v).replace(',', '.'));
        return isFinite(n) ? n : 0;
    }
    WS.fmt = fmt;
    WS.compact = compact;
    WS.normalize = normalize;

    // Quan sát phần tử khi xuất hiện trong khung nhìn (một lần)
    function whenVisible(el, cb, margin) {
        if (!('IntersectionObserver' in window)) { cb(el); return; }
        const io = new IntersectionObserver((entries) => {
            entries.forEach((en) => {
                if (en.isIntersecting) { io.unobserve(en.target); cb(en.target); }
            });
        }, { rootMargin: margin || '0px 0px -8% 0px', threshold: 0.08 });
        io.observe(el);
    }

    /* ------------------------------------------------------------------
       2. ẢNH ĐẠI DIỆN CHỮ CÁI + MENU ĐANG MỞ
       ------------------------------------------------------------------ */
    WS.initAvatars = function (scope) {
        $$('.ws-avatar[data-name]', scope).forEach((el) => {
            const name = (el.getAttribute('data-name') || '').trim();
            if (!name) return;
            const parts = name.split(/\s+/);
            const first = parts[0] ? parts[0].charAt(0) : '';
            const last = parts.length > 1 ? parts[parts.length - 1].charAt(0) : (parts[0].charAt(1) || '');
            el.textContent = (first + last).toUpperCase();
            let hash = 0;
            for (let i = 0; i < name.length; i++) hash = (hash * 31 + name.charCodeAt(i)) >>> 0;
            if (!el.hasAttribute('data-tone')) el.setAttribute('data-tone', String(hash % 6));
        });
    };
    WS.initAvatars();

    function markActive(selector) {
        const links = $$(selector);
        if (!links.length || links.some((a) => a.classList.contains('active'))) return;
        const path = window.location.pathname.replace(/\/+$/, '') || '/';
        let best = null, bestLen = -1;
        links.forEach((a) => {
            const prefixes = [];
            try { prefixes.push(new URL(a.href, window.location.origin).pathname.replace(/\/+$/, '')); } catch (e) { /* bỏ qua */ }
            (a.getAttribute('data-match') || '').split(',').forEach((p) => { if (p.trim()) prefixes.push(p.trim()); });
            prefixes.forEach((p) => {
                if ((path === p || path.indexOf(p + '/') === 0) && p.length > bestLen) { best = a; bestLen = p.length; }
            });
        });
        if (best) { best.classList.add('active'); best.setAttribute('aria-current', 'page'); }
    }
    markActive('.ws-sidebar .ws-nav-link[href]');
    markActive('.ws-bottom-nav a[href]');

    /* ------------------------------------------------------------------
       3. KHUNG ỨNG DỤNG
       ------------------------------------------------------------------ */
    // 3a. Thu gọn sidebar (lưu lựa chọn), tooltip tên menu khi thu gọn
    let navTips = [];
    function syncNavTooltips() {
        navTips.forEach((t) => t.dispose());
        navTips = [];
        if (!hasBS() || !root.classList.contains('ws-sidebar-mini') || window.innerWidth < 1200) return;
        $$('.ws-sidebar .ws-nav-link').forEach((a) => {
            const label = a.querySelector('span');
            if (label) navTips.push(new bootstrap.Tooltip(a, { title: label.textContent.trim(), placement: 'right', trigger: 'hover' }));
        });
    }
    $$('[data-ws-collapse]').forEach((btn) => {
        btn.addEventListener('click', () => {
            const mini = root.classList.toggle('ws-sidebar-mini');
            try { localStorage.setItem('ws-sidebar', mini ? 'mini' : 'full'); } catch (e) { /* bỏ qua */ }
            btn.setAttribute('aria-pressed', String(mini));
            syncNavTooltips();
            // Biểu đồ co giãn theo khung mới sau khi sidebar chuyển động xong
            setTimeout(() => window.dispatchEvent(new Event('resize')), 380);
        });
    });
    syncNavTooltips();

    // 3b. Topbar đổ bóng khi cuộn
    const topbar = $('.ws-topbar');
    // 3c. Lời chào theo giờ + đồng hồ trực tiếp
    function greeting(h) { return h < 11 ? 'Chào buổi sáng' : h < 14 ? 'Chào buổi trưa' : h < 18 ? 'Chào buổi chiều' : 'Chào buổi tối'; }
    $$('[data-ws-greeting]').forEach((el) => { el.textContent = greeting(new Date().getHours()); });
    const clocks = $$('[data-ws-clock]');
    if (clocks.length) {
        const tick = () => {
            const d = new Date();
            const t = [d.getHours(), d.getMinutes(), d.getSeconds()].map((x) => String(x).padStart(2, '0')).join(':');
            clocks.forEach((c) => { c.textContent = t; });
        };
        tick();
        setInterval(tick, 1000);
    }
    // 3d. Toàn màn hình
    $$('[data-ws-fullscreen]').forEach((btn) => {
        btn.addEventListener('click', () => {
            if (!doc.fullscreenElement) { root.requestFullscreen && root.requestFullscreen(); }
            else { doc.exitFullscreen && doc.exitFullscreen(); }
        });
    });
    doc.addEventListener('fullscreenchange', () => {
        $$('[data-ws-fullscreen] i').forEach((i) => {
            i.className = doc.fullscreenElement ? 'fas fa-compress' : 'fas fa-expand';
        });
    });
    // 3e. Phím "/" để tìm kiếm nhanh
    const topSearch = $('.ws-topbar-search input');
    doc.addEventListener('keydown', (e) => {
        if (!topSearch || e.key !== '/' || e.ctrlKey || e.metaKey || e.altKey) return;
        const tag = (doc.activeElement && doc.activeElement.tagName) || '';
        if (/INPUT|TEXTAREA|SELECT/.test(tag) || (doc.activeElement && doc.activeElement.isContentEditable)) return;
        e.preventDefault();
        topSearch.focus();
    });

    // Bootstrap tooltip cho các nút có data-bs-toggle="tooltip"
    if (hasBS()) $$('[data-bs-toggle="tooltip"]').forEach((el) => new bootstrap.Tooltip(el, { trigger: 'hover' }));

    /* ------------------------------------------------------------------
       4. HIỆU ỨNG TƯƠNG TÁC
       ------------------------------------------------------------------ */
    // 4a. Gợn sóng nước khi bấm
    const RIPPLE_SEL = '.btn, .ws-icon-btn, .ws-quick, .ws-nav-link, .ws-tab, .ws-bottom-nav a';
    doc.addEventListener('pointerdown', (e) => {
        if (reduceMotion || e.button !== 0) return;
        const host = e.target.closest(RIPPLE_SEL);
        if (!host || host.disabled || host.classList.contains('disabled')) return;
        const rect = host.getBoundingClientRect();
        const size = Math.max(rect.width, rect.height) * 2.2;
        const r = doc.createElement('span');
        r.className = 'ws-ripple';
        r.style.width = r.style.height = size + 'px';
        r.style.left = (e.clientX - rect.left - size / 2) + 'px';
        r.style.top = (e.clientY - rect.top - size / 2) + 'px';
        host.appendChild(r);
        r.addEventListener('animationend', () => r.remove());
    }, { passive: true });

    // 4b. Ánh sáng chạy theo con trỏ trên thẻ
    doc.addEventListener('pointermove', (e) => {
        const card = e.target.closest && e.target.closest('.ws-stat, .ws-quick, .ws-person-card');
        if (!card) return;
        const rect = card.getBoundingClientRect();
        card.style.setProperty('--mx', (e.clientX - rect.left) + 'px');
        card.style.setProperty('--my', (e.clientY - rect.top) + 'px');
    }, { passive: true });

    // 4c. Xuất hiện khi cuộn (có so le)
    WS.initReveal = function (scope) {
        $$('[data-reveal-stagger]', scope).forEach((group) => {
            Array.prototype.forEach.call(group.children, (child, i) => {
                if (!child.hasAttribute('data-reveal')) child.setAttribute('data-reveal', '');
                child.style.setProperty('--d', String(i));
            });
        });
        $$('[data-reveal]:not(.is-in)', scope).forEach((el) => {
            if (reduceMotion) { el.classList.add('is-in'); return; }
            whenVisible(el, (t) => t.classList.add('is-in'), '0px 0px -4% 0px');
        });
        // Dòng bảng xuất hiện so le
        $$('.ws-table > tbody', scope).forEach((tb) => {
            let i = 0;
            Array.prototype.forEach.call(tb.rows, (tr) => { tr.style.setProperty('--row', String(Math.min(i++, 14))); });
        });
    };
    WS.initReveal();

    /* ------------------------------------------------------------------
       5. SỐ ĐẾM ĐỘNG, MỰC NƯỚC, THANH TỈ LỆ, VÒNG TRÒN
       ------------------------------------------------------------------ */
    function animateValue(from, to, dur, onStep) {
        if (reduceMotion) { onStep(to); return; }
        const t0 = performance.now();
        const ease = (t) => (t === 1 ? 1 : 1 - Math.pow(2, -10 * t));
        const step = (now) => {
            const p = Math.min(1, (now - t0) / dur);
            onStep(from + (to - from) * ease(p));
            if (p < 1) requestAnimationFrame(step);
        };
        requestAnimationFrame(step);
    }
    WS.initCounters = function (scope) {
        $$('[data-count]', scope).forEach((el) => {
            const target = num(el.getAttribute('data-count'));
            const dec = parseInt(el.getAttribute('data-decimals') || '0', 10);
            const suffix = el.getAttribute('data-suffix') || '';
            whenVisible(el, () => animateValue(0, target, 1500, (v) => { el.textContent = fmt(v, dec) + suffix; }));
        });
        $$('.ws-liquid[data-level]', scope).forEach((el) => {
            const lv = Math.max(0, Math.min(100, num(el.getAttribute('data-level'))));
            whenVisible(el, () => setTimeout(() => el.style.setProperty('--level', String(lv)), 120));
        });
        $$('.ws-split [data-w]', scope).forEach((el) => {
            whenVisible(el, () => setTimeout(() => { el.style.width = Math.max(0, Math.min(100, num(el.getAttribute('data-w')))) + '%'; }, 100));
        });
        $$('.ws-ring[data-p]', scope).forEach((el) => {
            const p = Math.max(0, Math.min(100, num(el.getAttribute('data-p'))));
            whenVisible(el, () => animateValue(0, p, 1600, (v) => el.style.setProperty('--p', v.toFixed(2))));
        });
    };
    WS.initCounters();

    /* ------------------------------------------------------------------
       6. TOAST + HỘP THOẠI XÁC NHẬN
       ------------------------------------------------------------------ */
    const TOAST = {
        success: { icon: 'fa-circle-check', title: 'Thành công' },
        error: { icon: 'fa-circle-exclamation', title: 'Có lỗi xảy ra' },
        warning: { icon: 'fa-triangle-exclamation', title: 'Lưu ý' },
        info: { icon: 'fa-circle-info', title: 'Thông báo' }
    };
    let stack = null;
    WS.toast = function (type, message, title, duration) {
        const conf = TOAST[type] || TOAST.info;
        const dur = duration || (type === 'error' ? 7000 : 5000);
        if (!stack) {
            stack = doc.createElement('div');
            stack.className = 'ws-toast-stack';
            stack.setAttribute('aria-live', 'polite');
            stack.setAttribute('aria-atomic', 'false');
            doc.body.appendChild(stack);
        }
        const t = doc.createElement('div');
        t.className = 'ws-toast ws-toast--' + (TOAST[type] ? type : 'info');
        t.setAttribute('role', type === 'error' ? 'alert' : 'status');
        t.style.setProperty('--dur', dur + 'ms');
        t.innerHTML =
            '<span class="ws-toast-icon"><i class="fas ' + conf.icon + '"></i></span>' +
            '<div class="ws-toast-body"><b></b><p></p></div>' +
            '<button type="button" class="ws-toast-close" aria-label="Đóng thông báo"><i class="fas fa-xmark"></i></button>' +
            '<span class="ws-toast-bar"></span>';
        t.querySelector('b').textContent = title || conf.title;
        t.querySelector('p').textContent = message || '';
        stack.appendChild(t);
        let timer = null;
        const close = () => {
            if (t.classList.contains('is-leaving')) return;
            t.classList.add('is-leaving');
            t.addEventListener('animationend', () => t.remove(), { once: true });
        };
        const arm = (ms) => { clearTimeout(timer); timer = setTimeout(close, ms); };
        t.querySelector('.ws-toast-close').addEventListener('click', close);
        t.addEventListener('mouseenter', () => clearTimeout(timer));
        t.addEventListener('mouseleave', () => arm(1800));
        arm(dur);
        return t;
    };
    // Thông báo flash từ server (RedirectAttributes: success / error)
    $$('[data-flash]').forEach((el, i) => {
        const msg = el.getAttribute('data-message');
        if (msg) setTimeout(() => WS.toast(el.getAttribute('data-flash'), msg), 250 + i * 180);
    });

    // Hộp thoại xác nhận thay cho window.confirm()
    let confirmModal = null, confirmAction = null;
    function buildConfirm() {
        const wrap = doc.createElement('div');
        wrap.className = 'modal fade';
        wrap.tabIndex = -1;
        wrap.setAttribute('aria-hidden', 'true');
        wrap.innerHTML =
            '<div class="modal-dialog modal-dialog-centered"><div class="modal-content">' +
            '<div class="modal-body text-center p-4 pt-5 position-relative">' +
            '<button type="button" class="btn-close position-absolute top-0 end-0 m-3" data-bs-dismiss="modal" aria-label="Đóng"></button>' +
            '<div class="ws-confirm-icon"><i class="fas fa-triangle-exclamation"></i></div>' +
            '<h4 class="fw-800 mb-2 js-title"></h4><p class="text-muted mb-0 js-msg"></p></div>' +
            '<div class="modal-footer justify-content-center">' +
            '<button type="button" class="btn btn-light px-4" data-bs-dismiss="modal">Hủy bỏ</button>' +
            '<button type="button" class="btn btn-danger px-4 js-ok"></button></div></div></div>';
        doc.body.appendChild(wrap);
        wrap.querySelector('.js-ok').addEventListener('click', () => {
            const act = confirmAction;
            confirmAction = null;
            bootstrap.Modal.getOrCreateInstance(wrap).hide();
            if (act) act();
        });
        return wrap;
    }
    WS.confirm = function (opts, onOk) {
        if (!hasBS()) { if (window.confirm(opts.message || opts.title)) onOk(); return; }
        confirmModal = confirmModal || buildConfirm();
        const tone = opts.tone || 'danger';
        const icon = confirmModal.querySelector('.ws-confirm-icon');
        icon.className = 'ws-confirm-icon' + (tone !== 'danger' ? ' ws-confirm-icon--' + tone : '');
        icon.innerHTML = '<i class="fas ' + (opts.icon || (tone === 'success' ? 'fa-circle-check' : tone === 'primary' ? 'fa-circle-question' : 'fa-triangle-exclamation')) + '"></i>';
        confirmModal.querySelector('.js-title').textContent = opts.title || 'Bạn chắc chắn chứ?';
        confirmModal.querySelector('.js-msg').textContent = opts.message || '';
        const ok = confirmModal.querySelector('.js-ok');
        ok.className = 'btn px-4 js-ok btn-' + (tone === 'primary' ? 'primary' : tone);
        ok.textContent = opts.ok || 'Xác nhận';
        confirmAction = onOk;
        bootstrap.Modal.getOrCreateInstance(confirmModal).show();
    };
    function confirmOpts(el) {
        return {
            title: el.getAttribute('data-confirm-title'),
            message: el.getAttribute('data-confirm'),
            ok: el.getAttribute('data-confirm-ok'),
            tone: el.getAttribute('data-confirm-tone'),
            icon: el.getAttribute('data-confirm-icon')
        };
    }
    doc.addEventListener('click', (e) => {
        const el = e.target.closest('a[data-confirm], button[data-confirm]');
        if (!el) return;
        e.preventDefault();
        WS.confirm(confirmOpts(el), () => {
            WS.progress.start();
            if (el.tagName === 'A') { window.location.href = el.href; return; }
            const form = el.form || el.closest('form');
            if (form) { setLoading(form); HTMLFormElement.prototype.submit.call(form); }
        });
    });

    /* ------------------------------------------------------------------
       7. LỌC THEO TAB + TÌM KIẾM TỨC THÌ
       ------------------------------------------------------------------ */
    function applyFilter(target) {
        const st = target._wsFilter || { status: 'all', term: '' };
        const items = $$('[data-item]', target);
        let shown = 0;
        items.forEach((it) => {
            const okStatus = st.status === 'all' || (it.getAttribute('data-status') || '') === st.status;
            if (it._wsText === undefined) it._wsText = normalize(it.getAttribute('data-search') || it.textContent);
            const okTerm = !st.term || it._wsText.indexOf(st.term) !== -1;
            const visible = okStatus && okTerm;
            it.classList.toggle('ws-row-hidden', !visible);
            if (visible) shown++;
        });
        $$('[data-filter-empty]', target).forEach((e) => e.classList.toggle('is-shown', items.length > 0 && shown === 0));
        $$('[data-filter-count]').forEach((c) => {
            if (c.getAttribute('data-filter-count') === '#' + target.id) c.textContent = fmt(shown);
        });
    }
    function moveInk(tabs) {
        const ink = tabs.querySelector('.ws-tabs-ink');
        const act = tabs.querySelector('.ws-tab.active');
        if (!ink || !act) return;
        ink.style.width = act.offsetWidth + 'px';
        ink.style.height = act.offsetHeight + 'px';
        ink.style.transform = 'translate(' + act.offsetLeft + 'px,' + act.offsetTop + 'px)';
    }
    $$('.ws-tabs[data-filter-target]').forEach((tabs) => {
        const target = $(tabs.getAttribute('data-filter-target'));
        if (!target) return;
        target._wsFilter = target._wsFilter || { status: 'all', term: '' };
        const ink = doc.createElement('span');
        ink.className = 'ws-tabs-ink';
        tabs.insertBefore(ink, tabs.firstChild);
        const items = $$('[data-item]', target);
        $$('.ws-tab', tabs).forEach((tab) => {
            const f = tab.getAttribute('data-filter') || 'all';
            const c = tab.querySelector('.count');
            if (c) c.textContent = fmt(f === 'all' ? items.length : items.filter((i) => i.getAttribute('data-status') === f).length);
            tab.setAttribute('role', 'tab');
            tab.setAttribute('aria-selected', String(tab.classList.contains('active')));
            tab.addEventListener('click', () => {
                $$('.ws-tab', tabs).forEach((t) => { t.classList.remove('active'); t.setAttribute('aria-selected', 'false'); });
                tab.classList.add('active');
                tab.setAttribute('aria-selected', 'true');
                target._wsFilter.status = f;
                moveInk(tabs);
                applyFilter(target);
            });
        });
        tabs.setAttribute('role', 'tablist');
        // Tôn trọng tab được đánh dấu sẵn "active" trong HTML (VD: mặc định xem mục "Chờ xử lý")
        const preset = tabs.querySelector('.ws-tab.active');
        if (preset && (preset.getAttribute('data-filter') || 'all') !== 'all') {
            target._wsFilter.status = preset.getAttribute('data-filter');
            applyFilter(target);
        }
        requestAnimationFrame(() => moveInk(tabs));
        window.addEventListener('resize', () => moveInk(tabs));
    });
    $$('input[data-search-target]').forEach((input) => {
        const target = $(input.getAttribute('data-search-target'));
        if (!target) return;
        target._wsFilter = target._wsFilter || { status: 'all', term: '' };
        let timer = null;
        input.addEventListener('input', () => {
            clearTimeout(timer);
            timer = setTimeout(() => { target._wsFilter.term = normalize(input.value); applyFilter(target); }, 90);
        });
        input.addEventListener('keydown', (e) => { if (e.key === 'Escape') { input.value = ''; target._wsFilter.term = ''; applyFilter(target); } });
    });

    /* ------------------------------------------------------------------
       8. BIỂU MẪU
       ------------------------------------------------------------------ */
    // 8a. Hiện / ẩn mật khẩu
    doc.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-toggle-password]');
        if (!btn) return;
        const input = btn.parentElement.querySelector('input');
        if (!input) return;
        const show = input.type === 'password';
        input.type = show ? 'text' : 'password';
        btn.innerHTML = '<i class="fas ' + (show ? 'fa-eye-slash' : 'fa-eye') + '"></i>';
        btn.setAttribute('aria-label', show ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
    });
    // 8b. Độ mạnh mật khẩu
    const PASS_LABELS = ['', 'Rất yếu', 'Trung bình', 'Khá mạnh', 'Rất mạnh'];
    $$('input[data-strength]').forEach((input) => {
        const meter = $(input.getAttribute('data-strength'));
        if (!meter) return;
        const label = meter.nextElementSibling && meter.nextElementSibling.classList.contains('ws-pass-label') ? meter.nextElementSibling : null;
        input.addEventListener('input', () => {
            const v = input.value;
            let s = 0;
            if (v.length >= 6) s++;
            if (v.length >= 10) s++;
            if (/[a-z]/.test(v) && /[A-Z]/.test(v)) s++;
            if (/\d/.test(v) && /[^A-Za-z0-9]/.test(v)) s++;
            if (v && s === 0) s = 1;
            meter.setAttribute('data-score', String(Math.min(4, s)));
            if (label) label.textContent = v ? 'Độ mạnh: ' + PASS_LABELS[Math.min(4, s)] : '';
        });
    });
    // 8c. Xác nhận mật khẩu trùng khớp
    $$('input[data-match]').forEach((input) => {
        const other = $(input.getAttribute('data-match'));
        if (!other) return;
        const check = () => input.setCustomValidity(input.value && input.value !== other.value ? 'Mật khẩu xác nhận không khớp' : '');
        input.addEventListener('input', check);
        other.addEventListener('input', check);
    });
    // 8d. Đếm ký tự
    $$('[data-counter]').forEach((field) => {
        const out = $(field.getAttribute('data-counter'));
        const max = parseInt(field.getAttribute('maxlength') || '0', 10);
        if (!out) return;
        const upd = () => {
            const n = field.value.length;
            out.textContent = max ? fmt(n) + ' / ' + fmt(max) : fmt(n) + ' ký tự';
            out.classList.toggle('is-near', max && n > max * 0.9);
        };
        field.addEventListener('input', upd);
        upd();
    });
    // 8e. Chip gợi ý điền nhanh
    doc.addEventListener('click', (e) => {
        const chip = e.target.closest('.ws-chip[data-fill-target]');
        if (!chip) return;
        const input = $(chip.getAttribute('data-fill-target'));
        if (!input) return;
        input.value = chip.getAttribute('data-fill-value') || chip.textContent.trim();
        input.dispatchEvent(new Event('input', { bubbles: true }));
        $$('.ws-chip', chip.parentElement).forEach((c) => c.classList.remove('is-selected'));
        chip.classList.add('is-selected');
        const next = chip.getAttribute('data-focus') ? $(chip.getAttribute('data-focus')) : input;
        if (next) next.focus();
    });
    // 8f. Nút "đang xử lý" khi gửi biểu mẫu + xác nhận trước khi gửi
    function setLoading(form) {
        $$('[data-loading-text]', form).forEach((b) => {
            b.innerHTML = '<span class="spinner-border spinner-border-sm me-2" aria-hidden="true"></span>' + escapeHtml(b.getAttribute('data-loading-text'));
            b.classList.add('disabled');
            b.style.pointerEvents = 'none';
        });
    }
    doc.addEventListener('submit', (e) => {
        const form = e.target;
        if (!(form instanceof HTMLFormElement) || e.defaultPrevented) return;
        if (form.hasAttribute('data-confirm')) {
            e.preventDefault();
            WS.confirm(confirmOpts(form), () => { WS.progress.start(); setLoading(form); HTMLFormElement.prototype.submit.call(form); });
            return;
        }
        setLoading(form);
    });

    /* ------------------------------------------------------------------
       9. SAO CHÉP, LÊN ĐẦU TRANG, TIẾN TRÌNH CHUYỂN TRANG
       ------------------------------------------------------------------ */
    doc.addEventListener('click', (e) => {
        const btn = e.target.closest('[data-copy]');
        if (!btn) return;
        const text = btn.getAttribute('data-copy');
        const done = () => {
            btn.classList.add('is-copied');
            const ic = btn.querySelector('i');
            if (ic) ic.className = 'fas fa-check';
            WS.toast('success', '"' + text + '" đã được sao chép vào bộ nhớ tạm.', 'Đã sao chép', 2600);
            setTimeout(() => { btn.classList.remove('is-copied'); if (ic) ic.className = 'far fa-copy'; }, 2200);
        };
        if (navigator.clipboard && window.isSecureContext) {
            navigator.clipboard.writeText(text).then(done, () => fallbackCopy(text) && done());
        } else if (fallbackCopy(text)) { done(); }
    });
    function fallbackCopy(text) {
        const ta = doc.createElement('textarea');
        ta.value = text;
        ta.setAttribute('readonly', '');
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        doc.body.appendChild(ta);
        ta.select();
        let ok = false;
        try { ok = doc.execCommand('copy'); } catch (err) { ok = false; }
        ta.remove();
        return ok;
    }

    // Nút lên đầu trang với vòng tiến độ cuộn
    const toTop = doc.createElement('button');
    toTop.type = 'button';
    toTop.className = 'ws-to-top';
    toTop.setAttribute('aria-label', 'Lên đầu trang');
    toTop.innerHTML = '<svg viewBox="0 0 50 50" aria-hidden="true"><circle class="track" cx="25" cy="25" r="23"/><circle class="bar" cx="25" cy="25" r="23"/></svg><i class="fas fa-arrow-up"></i>';
    doc.body.appendChild(toTop);
    const ringBar = toTop.querySelector('.bar');
    const CIRC = 2 * Math.PI * 23;
    ringBar.style.strokeDasharray = String(CIRC);
    toTop.addEventListener('click', () => window.scrollTo({ top: 0, behavior: reduceMotion ? 'auto' : 'smooth' }));

    let ticking = false;
    function onScroll() {
        const y = window.scrollY || root.scrollTop;
        const max = Math.max(1, root.scrollHeight - window.innerHeight);
        if (topbar) topbar.classList.toggle('is-scrolled', y > 6);
        toTop.classList.toggle('is-visible', y > 320);
        ringBar.style.strokeDashoffset = String(CIRC * (1 - Math.min(1, y / max)));
        ticking = false;
    }
    window.addEventListener('scroll', () => { if (!ticking) { ticking = true; requestAnimationFrame(onScroll); } }, { passive: true });
    onScroll();

    // Thanh tiến trình khi rời trang
    const bar = doc.createElement('div');
    bar.className = 'ws-progress';
    bar.setAttribute('aria-hidden', 'true');
    doc.body.appendChild(bar);
    WS.progress = {
        start() { bar.classList.remove('is-active'); void bar.offsetWidth; bar.classList.add('is-active'); },
        done() { bar.classList.remove('is-active'); }
    };
    doc.addEventListener('click', (e) => {
        if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
        const a = e.target.closest('a[href]');
        if (!a || a.target === '_blank' || a.hasAttribute('download') || a.hasAttribute('data-bs-toggle')) return;
        const href = a.getAttribute('href');
        if (!href || href.charAt(0) === '#' || /^(javascript|mailto|tel):/i.test(href)) return;
        if (a.origin !== window.location.origin || /\/export(\b|$)/.test(a.pathname)) return;
        WS.progress.start();
    });
    doc.addEventListener('submit', (e) => { if (!e.defaultPrevented) WS.progress.start(); });
    window.addEventListener('pageshow', () => WS.progress.done());

    /* ------------------------------------------------------------------
       10. BIỂU ĐỒ CỘT SVG
       Cấu hình bằng thuộc tính trên phần tử .ws-chart[data-chart]:
         data-source   : bảng nguồn (tbody tr có data-month, data-year, data-<key>)
         data-series   : JSON [{key, name, color}] — vẽ chồng từ dưới lên
         data-extras   : JSON [{key, name, format}] — chỉ hiện trong tooltip
         data-format   : money | m3 | number
         data-reverse  : đảo thứ tự dòng (dữ liệu nguồn mới → cũ)
         data-limit    : số kỳ gần nhất hiển thị
         data-empty    : thông điệp khi không có dữ liệu
       ------------------------------------------------------------------ */
    function niceScale(max, count) {
        if (max <= 0) return { top: 1, step: 1 };
        const raw = max / count;
        const mag = Math.pow(10, Math.floor(Math.log10(raw)));
        const n = raw / mag;
        const step = (n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10) * mag;
        return { top: Math.ceil(max / step) * step, step };
    }
    function roundedTop(x, y, w, h, r) {
        r = Math.max(0, Math.min(r, h, w / 2));
        return 'M' + x + ',' + (y + h) + 'V' + (y + r) + 'A' + r + ',' + r + ' 0 0 1 ' + (x + r) + ',' + y +
            'H' + (x + w - r) + 'A' + r + ',' + r + ' 0 0 1 ' + (x + w) + ',' + (y + r) + 'V' + (y + h) + 'Z';
    }
    function readChart(el) {
        const src = $(el.getAttribute('data-source'));
        const series = JSON.parse(el.getAttribute('data-series') || '[]');
        const extras = JSON.parse(el.getAttribute('data-extras') || '[]');
        let rows = src ? $$('tbody tr[data-month]', src) : [];
        if (el.hasAttribute('data-reverse')) rows = rows.reverse();
        const limit = parseInt(el.getAttribute('data-limit') || '0', 10);
        if (limit && rows.length > limit) rows = rows.slice(rows.length - limit);
        const data = rows.map((tr) => {
            const m = tr.getAttribute('data-month'), y = tr.getAttribute('data-year');
            const d = { short: 'T' + m + '/' + String(y).slice(-2), long: 'Tháng ' + m + '/' + y, v: {} };
            series.concat(extras).forEach((s) => { d.v[s.key] = num(tr.getAttribute('data-' + s.key)); });
            d.total = series.reduce((acc, s) => acc + d.v[s.key], 0);
            return d;
        });
        return { el, series, extras, data, format: el.getAttribute('data-format') || 'number', empty: el.getAttribute('data-empty') || 'Chưa có dữ liệu để hiển thị.' };
    }
    function drawChart(cfg, animate) {
        const el = cfg.el, data = cfg.data, series = cfg.series;
        const n = data.length;
        if (!n || data.every((d) => d.total <= 0)) {
            el.innerHTML = '<div class="ws-chart-empty"><span class="ws-empty-icon mb-3"><i class="fas fa-chart-column"></i></span>' + escapeHtml(cfg.empty) + '</div>';
            return;
        }
        const W = Math.max(280, el.clientWidth || 600);
        const H = parseInt(el.getAttribute('data-height') || '260', 10);
        const m = { t: 28, r: 6, b: 30, l: 50 };
        const pw = W - m.l - m.r, ph = H - m.t - m.b;
        const max = Math.max.apply(null, data.map((d) => d.total));
        const sc = niceScale(max, 4);
        const yOf = (v) => m.t + ph - (v / sc.top) * ph;
        const band = pw / n;
        const bw = Math.max(6, Math.min(24, band * 0.56));
        const tickFmt = cfg.format === 'money' ? compact : (v) => fmt(v, 1);
        const every = band < 34 ? Math.ceil(34 / band) : 1;
        const maxIdx = data.reduce((bi, d, i) => (d.total > data[bi].total ? i : bi), 0);

        let s = '<svg width="' + W + '" height="' + H + '" viewBox="0 0 ' + W + ' ' + H + '" role="list" aria-label="' + escapeHtml(el.getAttribute('aria-label') || 'Biểu đồ') + '">';
        for (let v = 0; v <= sc.top + 1e-9; v += sc.step) {
            const y = Math.round(yOf(v)) + 0.5;
            if (v > 0) s += '<line class="grid" x1="' + m.l + '" x2="' + (W - m.r) + '" y1="' + y + '" y2="' + y + '"/>';
            s += '<text class="tick" x="' + (m.l - 10) + '" y="' + y + '" dy="0.32em" text-anchor="end">' + tickFmt(v) + '</text>';
        }
        const base = Math.round(yOf(0)) + 0.5;
        data.forEach((d, i) => {
            const cx = m.l + band * i + band / 2;
            const isLast = i === n - 1;
            const label = d.long + ': ' + series.map((se) => se.name + ' ' + formatBy(cfg.format, d.v[se.key])).join(', ');
            s += '<g class="col" tabindex="0" role="listitem" data-i="' + i + '" aria-label="' + escapeHtml(label) + '">';
            s += '<rect class="hover-band" x="' + (cx - band / 2 + 2) + '" y="' + m.t + '" width="' + Math.max(0, band - 4) + '" height="' + ph + '" rx="8"/>';
            let y0 = yOf(0), drawn = 0;
            const nonZero = series.filter((se) => d.v[se.key] > 0);
            series.forEach((se) => {
                const v = d.v[se.key];
                if (v <= 0) return;
                let h = (v / sc.top) * ph;
                if (drawn > 0) { y0 -= 2; h = Math.max(0, h - 2); }
                const top = y0 - h;
                const isTop = se === nonZero[nonZero.length - 1];
                const path = isTop ? roundedTop(cx - bw / 2, top, bw, h, 4) : 'M' + (cx - bw / 2) + ',' + top + 'h' + bw + 'v' + h + 'h' + (-bw) + 'Z';
                s += '<path class="bar" style="--i:' + i + '" fill="' + se.color + '" d="' + path + '"/>';
                y0 = top;
                drawn++;
            });
            if (isLast || (i === maxIdx && series.length === 1)) {
                s += '<text class="value-label" x="' + cx + '" y="' + (yOf(d.total) - 8) + '" text-anchor="middle">' + escapeHtml(cfg.format === 'money' ? compact(d.total) : fmt(d.total, 1)) + '</text>';
            }
            // Nhãn trục X thưa dần khi hẹp; luôn có nhãn kỳ cuối và không để nhãn khác chồng lên nó
            if (isLast || (i % every === 0 && n - 1 - i >= every)) {
                s += '<text class="tick tick--x' + (isLast ? ' is-current' : '') + '" x="' + cx + '" y="' + (H - 8) + '" text-anchor="middle">' + escapeHtml(d.short) + '</text>';
            }
            s += '<rect class="hit" x="' + (cx - band / 2) + '" y="' + m.t + '" width="' + band + '" height="' + (ph + m.b) + '"/>';
            s += '</g>';
        });
        s += '<line class="baseline" x1="' + m.l + '" x2="' + (W - m.r) + '" y1="' + base + '" y2="' + base + '"/></svg>';

        el.classList.toggle('is-animated', !!animate && !reduceMotion);
        el.innerHTML = s + '<div class="ws-chart-tip" aria-hidden="true"></div>';
        const tip = el.querySelector('.ws-chart-tip');
        const svg = el.querySelector('svg');

        const show = (g) => {
            const i = +g.getAttribute('data-i');
            const d = data[i];
            const cx = m.l + band * i + band / 2;
            $$('.col.is-active', svg).forEach((c) => c.classList.remove('is-active'));
            g.classList.add('is-active');
            el.classList.add('is-hovering');
            let html = '<b>' + escapeHtml(d.long) + '</b>';
            series.forEach((se) => {
                html += '<div class="row-line"><i class="ws-swatch" style="background:' + se.color + '"></i><span>' + escapeHtml(se.name) + '</span><span>' + formatBy(cfg.format, d.v[se.key]) + '</span></div>';
            });
            cfg.extras.forEach((ex) => {
                html += '<div class="row-line"><i class="ws-swatch" style="background:transparent"></i><span>' + escapeHtml(ex.name) + '</span><span>' + formatBy(ex.format || 'number', d.v[ex.key]) + '</span></div>';
            });
            if (series.length > 1) html += '<div class="row-line total"><span>Tổng cộng</span><span>' + formatBy(cfg.format, d.total) + '</span></div>';
            tip.innerHTML = html;
            const tw = tip.offsetWidth || 180;
            tip.style.left = Math.max(tw / 2, Math.min(W - tw / 2, cx)) + 'px';
            tip.style.top = Math.max(m.t + 10, yOf(d.total)) + 'px';
            tip.classList.add('is-shown');
        };
        const hide = () => {
            tip.classList.remove('is-shown');
            el.classList.remove('is-hovering');
            $$('.col.is-active', svg).forEach((c) => c.classList.remove('is-active'));
        };
        $$('.col', svg).forEach((g) => {
            g.addEventListener('pointerenter', () => show(g));
            g.addEventListener('focus', () => show(g));
            g.addEventListener('click', () => show(g));
            g.addEventListener('blur', hide);
            g.addEventListener('keydown', (e) => {
                const i = +g.getAttribute('data-i');
                const next = e.key === 'ArrowRight' ? i + 1 : e.key === 'ArrowLeft' ? i - 1 : -1;
                const tgt = next >= 0 && svg.querySelector('.col[data-i="' + next + '"]');
                if (tgt) { e.preventDefault(); tgt.focus(); }
                if (e.key === 'Escape') { hide(); g.blur(); }
            });
        });
        svg.addEventListener('pointerleave', hide);
    }
    WS.initCharts = function (scope) {
        $$('.ws-chart[data-chart]', scope).forEach((el) => {
            let cfg;
            try { cfg = readChart(el); } catch (err) { console.warn('[WaterSys] Lỗi cấu hình biểu đồ', err); return; }
            el._wsChart = cfg;
            drawChart(cfg, false);
            el.classList.remove('is-animated');
            whenVisible(el, () => drawChart(cfg, true), '0px 0px -10% 0px');
            let lastW = el.clientWidth, timer = null;
            const redraw = () => {
                if (Math.abs(el.clientWidth - lastW) < 4) return;
                lastW = el.clientWidth;
                clearTimeout(timer);
                timer = setTimeout(() => drawChart(cfg, false), 120);
            };
            if ('ResizeObserver' in window) new ResizeObserver(redraw).observe(el);
            else window.addEventListener('resize', redraw);
        });
    };
    WS.initCharts();
})();
