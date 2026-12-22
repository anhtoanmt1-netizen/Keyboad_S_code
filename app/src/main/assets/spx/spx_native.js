/* ============================================================
   SPX Express – cầu nối giữa web app và bàn phím Android (Keyboard Scan - SPX)
   ------------------------------------------------------------
   Web app chạy trong WebView nằm TRONG bàn phím, nên bàn phím chính là bộ gõ:
   - Ô nhập trên trang không tự mở bàn phím hệ thống. Chạm vào ô thì trang báo cho bàn phím,
     bàn phím hiện hàng phím gõ ngay bên dưới và gửi từng phím trở lại trang (SPXN.key ...).
   - Màu sắc giữ nguyên như bản gốc của trang; chỉ font chữ đồng bộ theo bàn phím (SPXN.setTheme, có thể tắt trong Cài đặt).
   - Chọn Tỉnh (select), xuất / chia sẻ file, sao chép dùng hộp thoại và chức năng của Android.
   Khi mở bằng trình duyệt thường (không có SpxNative) file này không đổi gì cả.
   ============================================================ */
(function () {
  'use strict';
  const N = window.SpxNative || null;
  const hasNative = !!N;
  const root = document.documentElement;
  const SYNC_KEY = 'spx_sync_theme';

  const lsGet = (k, d) => { try { const v = localStorage.getItem(k); return v === null ? d : v; } catch (e) { return d; } };
  const lsSet = (k, v) => { try { localStorage.setItem(k, v); } catch (e) { } };

  /* ---------------------------------------------------------- 1. Font chữ theo bàn phím (màu sắc giữ nguyên như trang gốc) ---------------------------------------------------------- */
  let theme = null;
  const syncOn = () => lsGet(SYNC_KEY, '1') !== '0';

  function fontStyleEl() {
    let el = document.getElementById('spx-font');
    if (!el) { el = document.createElement('style'); el.id = 'spx-font'; (document.head || root).appendChild(el); }
    return el;
  }

  function applyTheme() {
    const chk = document.getElementById('optSync');
    if (chk) chk.checked = syncOn();
    if (!theme || !syncOn()) { fontStyleEl().textContent = ''; return; }   // tắt đồng bộ: dùng Montserrat gốc của trang
    let css = '';
    if (theme.fontUrl) css += '@font-face{font-family:"SpxKb";src:url("' + theme.fontUrl + '") format("truetype");font-weight:100 900;font-display:swap}\n';
    if (theme.fontCss) css += 'body,input,select,button,textarea{font-family:' + theme.fontCss + '!important}\n';
    fontStyleEl().textContent = css;
  }

  /* ---------------------------------------------------------- 2. Ô nhập: bàn phím Android gửi phím vào trang ---------------------------------------------------------- */
  const TEXT_TYPES = ['text', 'search', 'url', 'tel', 'email', 'number', 'password', ''];
  const isText = el => !!el && el.nodeType === 1 && ((el.tagName === 'INPUT' && TEXT_TYPES.indexOf((el.getAttribute('type') || 'text').toLowerCase()) >= 0 && !el.disabled) || (el.tagName === 'TEXTAREA' && !el.disabled));

  const origFocus = HTMLElement.prototype.focus;
  const origBlur = HTMLElement.prototype.blur;
  let active = null;        // ô đang nhận phím từ bàn phím Android
  let lastRealFocus = null; // ô đã nhận sự kiện focus (thật hoặc do mình phát) - tránh phát trùng

  window.addEventListener('focus', e => { lastRealFocus = e.target; }, true);
  window.addEventListener('blur', e => { if (lastRealFocus === e.target) lastRealFocus = null; }, true);

  function synth(el, type, bubbles) {
    try { el.dispatchEvent(new FocusEvent(type, { bubbles: bubbles, cancelable: false, relatedTarget: null })); } catch (e) { }
  }

  function notify() {
    document.body.classList.toggle('spx-kb', !!active);
    root.classList.toggle('kbopen', !!active);
    if (!N) return;
    try { N.onInput(!!active, active ? ((active.getAttribute('type') || 'text').toLowerCase()) : ''); } catch (e) { }
  }

  function enter(el) {
    el.classList.add('spx-act');
    try { origFocus.call(el, { preventScroll: true }); } catch (e) { }
    if (lastRealFocus !== el) {            // WebView nằm trong cửa sổ bàn phím nên có thể không nhận focus thật: phát thay để trang chạy đúng
      synth(el, 'focus', false);
      synth(el, 'focusin', true);
    }
  }

  function leave(el) {
    el.classList.remove('spx-act');
    if (lastRealFocus === el) {
      try { origBlur.call(el); } catch (e) { }
      if (lastRealFocus === el) {
        lastRealFocus = null;
        synth(el, 'blur', false);
        synth(el, 'focusout', true);
      }
    }
    try { el.dispatchEvent(new Event('change', { bubbles: true })); } catch (e) { }
  }

  let comp = null;          // vùng đang soạn (Telex): {el, start, len}

  function setActive(el) {
    if (el === active) { if (el) ensureVisible(); return; }
    const old = active;
    active = el;
    comp = null;
    if (old) leave(old);
    if (el) {
      enter(el);
      try { const n = (el.value || '').length; if (el.setSelectionRange && el.type !== 'number' && el.type !== 'email') el.setSelectionRange(n, n); } catch (e) { }
    }
    notify();
    if (el) ensureVisible();
  }

  function ensureVisible() {
    const go = () => {
      if (!active) return;
      try { active.scrollIntoView({ block: 'center', inline: 'nearest', behavior: 'auto' }); } catch (e) { }
      if (typeof window.dispatchEvent === 'function') { try { window.dispatchEvent(new Event('scroll')); } catch (e) { } }
    };
    setTimeout(go, 30); setTimeout(go, 220); setTimeout(go, 520);
  }

  if (hasNative) {
    // Trang tự gọi .focus() (sau khi quét, chọn Ward...) thì cũng chuyển cho bàn phím Android
    HTMLElement.prototype.focus = function () {
      if (isText(this)) { setActive(this); return; }
      return origFocus.apply(this, arguments);
    };
    HTMLElement.prototype.blur = function () {
      if (this === active) { setActive(null); return; }
      return origBlur.apply(this, arguments);
    };

    document.addEventListener('click', e => {
      const t = e.target && e.target.closest ? e.target.closest('input,textarea') : null;
      if (t && isText(t)) { setActive(t); return; }
      if (e.target && e.target.closest && e.target.closest('.spx-keep')) return;
      if (active) setTimeout(() => setActive(null), 0);   // chạm chỗ khác: cho trang xử lý xong rồi mới thu bàn phím
    }, true);

    // Không cho Chromium tự mở bàn phím hệ thống trên các ô nhập
    const mark = el => { if (isText(el) && el.getAttribute('inputmode') !== 'none') el.setAttribute('inputmode', 'none'); };
    const markAll = scope => { (scope.querySelectorAll ? scope.querySelectorAll('input,textarea') : []).forEach(mark); if (scope.nodeType === 1) mark(scope); };
    const startMark = () => {
      markAll(document);
      new MutationObserver(list => { for (const m of list) m.addedNodes.forEach(n => { if (n.nodeType === 1) markAll(n); }); })
        .observe(document.body, { childList: true, subtree: true });
    };
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', startMark); else startMark();
  }

  function fire(el, type, init) {
    let ev;
    try { ev = new InputEvent(type, Object.assign({ bubbles: true, cancelable: false }, init || {})); } catch (e) { ev = new Event(type, { bubbles: true }); }
    el.dispatchEvent(ev);
  }

  function selOf(el) {
    let a = null, b = null;
    try { a = el.selectionStart; b = el.selectionEnd; } catch (e) { }
    if (a === null || a === undefined) { a = b = (el.value || '').length; }
    return [a, b];
  }

  function setVal(el, v, caret) {
    el.value = v;
    try { if (el.setSelectionRange) el.setSelectionRange(caret, caret); } catch (e) { }
  }

  const API = {
    hasNative: hasNative,
    key: function (s) {                       // chèn văn bản tại con trỏ
      const el = active; if (!el || s === undefined || s === null) return false;
      s = String(s);
      let [a, b] = selOf(el);
      const v = el.value || '';
      let ins = s;
      const max = el.maxLength > 0 ? el.maxLength : -1;
      if (max > 0) ins = ins.slice(0, Math.max(0, max - (v.length - (b - a))));
      if (!ins && s) return true;
      setVal(el, v.slice(0, a) + ins + v.slice(b), a + ins.length);
      fire(el, 'input', { data: ins, inputType: 'insertText' });
      return true;
    },
    backspace: function () {
      const el = active; if (!el) return false;
      let [a, b] = selOf(el);
      const v = el.value || '';
      if (a === b) { if (a <= 0) return true; a = a - 1; }
      setVal(el, v.slice(0, a) + v.slice(b), a);
      fire(el, 'input', { data: null, inputType: 'deleteContentBackward' });
      return true;
    },
    move: function (dir) {
      const el = active; if (!el) return false;
      const [a, b] = selOf(el);
      let p = (dir > 0 ? Math.max(a, b) : Math.min(a, b)) + (dir > 0 ? 1 : -1);
      if (a !== b) p = dir > 0 ? Math.max(a, b) : Math.min(a, b);
      p = Math.max(0, Math.min((el.value || '').length, p));
      try { el.setSelectionRange(p, p); } catch (e) { }
      return true;
    },
    enter: function () {
      const el = active; if (!el) return false;
      const init = { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true };
      let prevented = false;
      ['keydown', 'keypress', 'keyup'].forEach(t => {
        let ev;
        try { ev = new KeyboardEvent(t, init); } catch (e) { ev = new Event(t, { bubbles: true, cancelable: true }); }
        try { Object.defineProperty(ev, 'keyCode', { get: () => 13 }); Object.defineProperty(ev, 'which', { get: () => 13 }); } catch (e) { }
        el.dispatchEvent(ev);
        if (ev.defaultPrevented) prevented = true;
      });
      if (active === el && !prevented) setActive(null);   // Enter không có xử lý riêng: thu bàn phím
      return true;
    },
    insertText: function (s) {                // thay toàn bộ nội dung ô đang chọn (dùng cho Dán)
      const el = active; if (!el) return false;
      setVal(el, String(s || ''), String(s || '').length);
      fire(el, 'input', { data: String(s || ''), inputType: 'insertFromPaste' });
      return true;
    },
    compose: function (text, fresh) {         // Telex: thay vùng đang soạn bằng chữ mới (dấu tiếng Việt)
      const el = active; if (!el) return false;
      text = String(text || '');
      if (fresh) comp = null;
      const v = el.value || '';
      if (!comp || comp.el !== el) {
        const [a, b] = selOf(el);
        comp = { el: el, start: a, len: b - a };
      }
      const s0 = comp.start, e0 = comp.start + comp.len;
      setVal(el, v.slice(0, s0) + text + v.slice(e0), s0 + text.length);
      comp.len = text.length;
      fire(el, 'input', { data: text, inputType: 'insertCompositionText' });
      if (!text) comp = null;
      return true;
    },
    endCompose: function () { comp = null; return true; },
    confirm: function (msg) {                 // thay hộp xác nhận gốc của trình duyệt (WebView trong bàn phím không hiện được)
      if (!hasNative) return Promise.resolve(window.confirm(msg));
      return new Promise(res => {
        const ov = document.createElement('div');
        ov.className = 'spx-selov spx-keep';
        ov.innerHTML = '<div class="spx-selbox" style="flex-direction:column;padding:16px;gap:14px"><div style="font-size:15px;font-weight:700;line-height:1.45"></div><div style="display:flex;gap:10px"><button type="button" class="spx-btn no" style="flex:1;height:42px;border-radius:12px;background:rgba(var(--brand-rgb),.12);color:var(--brand);font-weight:800;font-size:14px">Hủy</button><button type="button" class="spx-btn ok" style="flex:1;height:42px;border-radius:12px;background:var(--brand);color:#fff;font-weight:800;font-size:14px">Vẫn xuất</button></div></div>';
        ov.firstChild.firstChild.textContent = String(msg);
        const done = v => { ov.remove(); res(v); };
        ov.querySelector('.ok').onclick = () => done(true);
        ov.querySelector('.no').onclick = () => done(false);
        ov.addEventListener('click', e => { if (e.target === ov) done(false); });
        document.body.appendChild(ov);
      });
    },
    setFull: function (full) {                // nút phóng to / thu nhỏ trên đầu trang
      const ic = document.getElementById('fullIco');
      if (ic) ic.innerHTML = full
        ? '<path d="M9 4v5H4M15 4v5h5M9 20v-5H4M15 20v-5h5"/>'
        : '<path d="M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"/>';
      const b = document.getElementById('btnFull'); if (b) b.title = full ? 'Thu nhỏ' : 'Phóng to';
    },
    closeInput: function () { setActive(null); },
    relayout: function () { ensureVisible(); },
    leave: function () {                      // chuyển khỏi bảng SPX: đóng camera, thu bàn phím
      setActive(null);
      const ov = document.getElementById('scanOv');
      const cl = document.getElementById('scClose');
      if (ov && cl && ov.classList.contains('show')) { try { cl.click(); } catch (e) { } }
      closeSelect();
    },
    setTheme: function (t) { theme = (typeof t === 'string') ? JSON.parse(t) : t; applyTheme(); },
    syncOn: syncOn,
    copy: function (text) { if (!N) return false; try { return !!N.copyText(String(text)); } catch (e) { return false; } },
    paste: function () { if (!N) return ''; try { return String(N.readClipboard() || ''); } catch (e) { return ''; } },
    saveFile: function (file, mode) {         // mode: 'share' | 'save'
      if (!N) return false;
      const r = new FileReader();
      r.onload = () => {
        const b64 = String(r.result).split(',')[1] || '';
        try { N.saveFile(file.name || 'spx.xlsx', file.type || 'application/octet-stream', b64, mode || 'save'); } catch (e) { }
      };
      r.readAsDataURL(file);
      return true;
    }
  };
  window.SPXN = API;

  /* ---------------------------------------------------------- 3. Chọn Tỉnh: hộp chọn riêng (hộp chọn gốc của WebView không hiện được trong cửa sổ bàn phím) ---------------------------------------------------------- */
  let selOv = null;
  function closeSelect() { if (selOv) { selOv.remove(); selOv = null; } }
  function openSelect(sel) {
    closeSelect();
    const ov = document.createElement('div');
    ov.className = 'spx-selov spx-keep';
    const box = document.createElement('div'); box.className = 'spx-selbox';
    const list = document.createElement('div'); list.className = 'spx-sellist';
    [].slice.call(sel.options).forEach(o => {
      const it = document.createElement('div');
      it.className = 'spx-selit' + (o.value === sel.value ? ' on' : '');
      it.textContent = o.textContent || o.value || '—';
      it.onclick = ev => {
        ev.stopPropagation();
        sel.value = o.value;
        sel.dispatchEvent(new Event('input', { bubbles: true }));
        sel.dispatchEvent(new Event('change', { bubbles: true }));
        closeSelect();
      };
      list.appendChild(it);
    });
    box.appendChild(list); ov.appendChild(box);
    ov.addEventListener('click', ev => { if (ev.target === ov) closeSelect(); });
    document.body.appendChild(ov);
    selOv = ov;
    const cur = list.querySelector('.on'); if (cur) try { cur.scrollIntoView({ block: 'center' }); } catch (e) { }
  }
  if (hasNative) {
    const block = e => {
      const s = e.target && e.target.closest ? e.target.closest('select') : null;
      if (!s || s.disabled) return;
      e.preventDefault(); e.stopPropagation();
      if (e.type === 'click') { setActive(null); openSelect(s); }
    };
    document.addEventListener('mousedown', block, true);
    document.addEventListener('click', block, true);
  }

  /* ---------------------------------------------------------- 4. Giao diện cho các thành phần thêm ---------------------------------------------------------- */
  const css = document.createElement('style');
  css.textContent = [
    'input.spx-act,textarea.spx-act{border-color:var(--brand)!important;box-shadow:0 0 0 3px rgba(var(--brand-rgb),.18)}',
    'html.kbopen header{display:none}',
    'html.kbopen .bar{display:none!important}',
    '.ib[hidden]{display:none}',
    'html.kbopen body{padding-bottom:14px}',
    'html.kbopen main{margin-top:6px}',
    '.spx-selov{position:fixed;inset:0;z-index:2000;background:rgba(0,0,0,.5);display:flex;align-items:center;justify-content:center;padding:12px}',
    '.spx-selbox{width:100%;max-width:420px;max-height:100%;background:var(--card);color:var(--text);border:1px solid var(--line);border-radius:var(--r,15px);box-shadow:0 12px 32px rgba(0,0,0,.4);overflow:hidden;display:flex}',
    '.spx-sellist{overflow:auto;flex:1;max-height:calc(var(--vh,1vh)*100 - 24px);-webkit-overflow-scrolling:touch}',
    '.spx-selit{padding:12px 16px;font-size:15px;font-weight:600;border-bottom:1px solid var(--line)}',
    '.spx-selit:last-child{border:0}',
    '.spx-selit.on{background:rgba(var(--brand-rgb),.16);color:var(--brand)}',
    '.spx-selit:active{background:rgba(var(--brand-rgb),.22)}',
    '.spx-paste{margin-top:6px;width:100%;height:36px;border-radius:10px;background:rgba(var(--brand-rgb),.12);color:var(--brand);font-weight:800;font-size:12.5px}'
  ].join('\n');
  (document.head || root).appendChild(css);

  function onReady() {
    // Công tắc "Đồng bộ màu & font với bàn phím" trong Cài đặt của trang
    const chk = document.getElementById('optSync');
    if (chk) chk.onchange = () => { lsSet(SYNC_KEY, chk.checked ? '1' : '0'); applyTheme(); };
    applyTheme();
    const bf = document.getElementById('btnFull');
    if (bf && hasNative) { bf.hidden = false; API.setFull(false); bf.onclick = () => { try { N.toggleSize(); } catch (e) { } }; }
    // Nút Dán cạnh ô link Google Sheet (bàn phím này là bộ gõ nên không có thao tác dán sẵn trong ô)
    const url = document.getElementById('sheetUrl');
    if (hasNative && url && !document.getElementById('spxPaste')) {
      const b = document.createElement('button');
      b.type = 'button'; b.id = 'spxPaste'; b.className = 'spx-paste'; b.textContent = 'Dán link từ Clipboard';
      b.onclick = () => { const t = API.paste(); if (!t) return; setActive(url); API.insertText(t.trim()); };
      url.parentNode.insertBefore(b, url.nextSibling);
    }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', onReady); else onReady();
})();
