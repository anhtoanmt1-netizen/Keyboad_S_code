/* ============================================================
   SPX Express – cầu nối giữa web app và Android (màn hình Scan-Qr-SPX của Keyboard Scan - SPX)
   ------------------------------------------------------------
   Web app chạy trong WebView của màn hình riêng SpxActivity (một cửa sổ thật), nên ô nhập, chọn Tỉnh... dùng đúng cơ chế của Android.
   File này chỉ nối những việc WebView không tự làm được:
   - "Xong & xuất Excel" / tải lại file: mở bảng chọn vị trí lưu của điện thoại; chia sẻ: bảng chia sẻ của Android.
   - Sao chép mã vào Clipboard.
   - Hộp xác nhận trong trang (thay confirm() gốc).
   - Font chữ theo bàn phím (màu sắc giữ nguyên như trang gốc), nút Back, nhả camera khi rời màn hình.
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

  /* ---- Font chữ theo bàn phím (màu sắc giữ nguyên như trang gốc) ---- */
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
    if (!theme || !syncOn()) { fontStyleEl().textContent = ''; return; }   // tắt đồng bộ: Montserrat gốc của trang
    let css = '';
    if (theme.fontUrl) css += '@font-face{font-family:"SpxKb";src:url("' + theme.fontUrl + '") format("truetype");font-weight:100 900;font-display:swap}\n';
    if (theme.fontCss) css += 'body,input,select,button,textarea{font-family:' + theme.fontCss + '!important}\n';
    fontStyleEl().textContent = css;
  }

  /* ---- Nút Back: đóng lớp phủ đang mở trước, hết lớp phủ mới thoát màn hình ---- */
  function closeTopOverlay() {
    const scan = document.getElementById('scanOv'), cl = document.getElementById('scClose');
    if (scan && cl && scan.classList.contains('show')) { try { cl.click(); } catch (e) { } return true; }
    const ovs = document.querySelectorAll('.ov.show,.spx-selov');
    if (!ovs.length) return false;
    const top = ovs[ovs.length - 1];
    if (top.classList.contains('spx-selov')) top.remove(); else top.classList.remove('show');
    return true;
  }

  /* ---- Quét bằng camera gốc của app (CameraX + ML Kit, giống phần Quét của bàn phím) ---- */
  const nativeScan = hasNative && typeof N.hasNativeScan === 'function' && !!N.hasNativeScan();
  const cap = { torch: false, maxZoom: 1 };
  let scanning = false;
  const rdwRect = () => { const r = document.getElementById('rdw').getBoundingClientRect(); return [r.left, r.top, r.width, r.height]; };
  const syncRect = () => { if (!scanning) return; const [x, y, w, h] = rdwRect(); try { N.moveScan(x, y, w, h); } catch (e) { } };
  window.addEventListener('resize', () => setTimeout(syncRect, 60));

  const API = {
    hasNative: hasNative,
    nativeScan: nativeScan,
    startScan: function () {                   // đặt khung camera gốc đúng chỗ khung quét của trang
      scanning = true; cap.torch = false; cap.maxZoom = 1;
      requestAnimationFrame(() => requestAnimationFrame(() => {
        if (!scanning) return;
        const [x, y, w, h] = rdwRect();
        try { N.startScan(x, y, w, h); } catch (e) { }
      }));
      setTimeout(syncRect, 350); setTimeout(syncRect, 900);
    },
    stopScan: function () { if (!scanning) return; scanning = false; try { N.stopScan(); } catch (e) { } },
    setCaps: function (torch, maxZoom) {       // camera gốc báo máy có đèn / zoom
      cap.torch = !!torch; cap.maxZoom = +maxZoom || 1;
      if (typeof window.__spxCaps === 'function') window.__spxCaps();
    },
    scanFailed: function () { scanning = false; const b = document.getElementById('scClose'); if (b) b.click(); },
    onNativeScan: function (text) { if (typeof window.__spxOnScan === 'function') window.__spxOnScan(String(text)); },
    fakeTrack: function () {
      return { getCapabilities: function () {
        const c = { focusMode: ['continuous', 'single-shot'] };
        if (cap.torch) c.torch = true;
        if (cap.maxZoom > 1.05) c.zoom = { min: 1, max: cap.maxZoom };
        return c;
      } };
    },
    applyCam: function (c) {                   // ánh xạ ràng buộc kiểu trình duyệt sang camera gốc
      const a = ((c && c.advanced) || [])[0] || {};
      try { if ('torch' in a) N.setTorch(!!a.torch); if ('zoom' in a) N.setZoom(+a.zoom); } catch (e) { }
      return Promise.resolve(true);
    },
    focusAt: function (cx, cy) { try { N.focusAt(cx, cy); } catch (e) { } },
    setTheme: function (t) { theme = (typeof t === 'string') ? JSON.parse(t) : t; applyTheme(); },
    syncOn: syncOn,
    back: function () { return closeTopOverlay(); },
    leave: function () {                       // rời màn hình / mở hộp thoại hệ thống: nhả camera của trang
      const ov = document.getElementById('scanOv'), cl = document.getElementById('scClose');
      if (ov && cl && ov.classList.contains('show')) { try { cl.click(); } catch (e) { } }
    },
    copy: function (text) { if (!N) return false; try { return !!N.copyText(String(text)); } catch (e) { return false; } },
    saveFile: function (file, mode) {          // mode: 'save' (bảng chọn vị trí lưu) | 'share' (bảng chia sẻ)
      if (!N) return false;
      const r = new FileReader();
      r.onload = () => {
        const b64 = String(r.result).split(',')[1] || '';
        try { N.saveFile(file.name || 'spx.xlsx', file.type || 'application/octet-stream', b64, mode || 'save'); } catch (e) { }
      };
      r.readAsDataURL(file);
      return true;
    },
    confirm: function (msg) {                  // hộp xác nhận trong trang
      if (!hasNative) return Promise.resolve(window.confirm(msg));
      return new Promise(res => {
        const ov = document.createElement('div');
        ov.className = 'spx-selov';
        ov.innerHTML = '<div class="spx-selbox" style="flex-direction:column;padding:16px;gap:14px"><div style="font-size:15px;font-weight:700;line-height:1.45"></div><div style="display:flex;gap:10px"><button type="button" class="no" style="flex:1;height:42px;border-radius:12px;background:rgba(var(--brand-rgb),.12);color:var(--brand);font-weight:800;font-size:14px">Hủy</button><button type="button" class="ok" style="flex:1;height:42px;border-radius:12px;background:var(--brand);color:#fff;font-weight:800;font-size:14px">Vẫn xuất</button></div></div>';
        ov.firstChild.firstChild.textContent = String(msg);
        const done = v => { ov.remove(); res(v); };
        ov.querySelector('.ok').onclick = () => done(true);
        ov.querySelector('.no').onclick = () => done(false);
        ov.addEventListener('click', e => { if (e.target === ov) done(false); });
        document.body.appendChild(ov);
      });
    }
  };
  window.SPXN = API;

  const css = document.createElement('style');
  css.textContent = [
    '.ib[hidden]{display:none}',
    '.spx-selov{position:fixed;inset:0;z-index:2000;background:rgba(0,0,0,.5);display:flex;align-items:center;justify-content:center;padding:12px}',
    '.spx-selbox{width:100%;max-width:420px;max-height:100%;background:var(--card);color:var(--text);border:1px solid var(--line);border-radius:var(--r,15px);box-shadow:0 12px 32px rgba(0,0,0,.4);overflow:hidden;display:flex}'
  ].join('\n');
  (document.head || root).appendChild(css);

  function onReady() {
    const chk = document.getElementById('optSync');
    if (chk) chk.onchange = () => { lsSet(SYNC_KEY, chk.checked ? '1' : '0'); applyTheme(); };
    applyTheme();
    // Nút "Thu về bàn phím" (cùng hàng với nút Cài đặt): chỉ có khi chạy trong ứng dụng
    const kb = document.getElementById('btnKb');
    if (kb && hasNative) { kb.hidden = false; kb.onclick = () => { try { N.closeToKeyboard(); } catch (e) { } }; }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', onReady); else onReady();
})();
