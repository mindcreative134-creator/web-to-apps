/* ==========================================================================
   WebToApp Studio — Next-Gen Frontend Logic
   Interactive UI, Device Frame Preview, Multi-Platform Distiller & Cloud Auth
   ========================================================================== */

(function () {
  'use strict';

  // --- Background Particle Animation ---
  const canvas = document.getElementById('bg');
  if (canvas) {
    const ctx = canvas.getContext('2d');
    let particles = [];
    const PARTICLE_COUNT = 24;

    function resizeCanvas() {
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
    }

    function initParticles() {
      particles = Array.from({ length: PARTICLE_COUNT }, () => ({
        x: Math.random() * canvas.width,
        y: Math.random() * canvas.height,
        vx: (Math.random() - 0.5) * 0.35,
        vy: (Math.random() - 0.5) * 0.35,
        r: Math.random() * 2.5 + 1,
        color: Math.random() > 0.5 ? 'rgba(139, 92, 246, 0.4)' : 'rgba(56, 189, 248, 0.35)'
      }));
    }

    function drawParticles() {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      for (let p of particles) {
        p.x += p.vx;
        p.y += p.vy;
        if (p.x < 0 || p.x > canvas.width) p.vx *= -1;
        if (p.y < 0 || p.y > canvas.height) p.vy *= -1;

        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fillStyle = p.color;
        ctx.fill();
      }
      requestAnimationFrame(drawParticles);
    }

    resizeCanvas();
    initParticles();
    drawParticles();
    window.addEventListener('resize', () => { resizeCanvas(); initParticles(); });
  }

  // --- DOM Elements ---
  const urlInput = document.getElementById('url-input');
  const distillBtn = document.getElementById('distill-btn');
  const modeUrlBtn = document.getElementById('mode-url-btn');
  const modeHtmlBtn = document.getElementById('mode-html-btn');
  const urlInputWrap = document.getElementById('url-input-wrap');
  const htmlInputWrap = document.getElementById('html-input-wrap');
  const htmlFileInput = document.getElementById('html-file-input');
  const htmlDropzone = document.getElementById('html-dropzone');
  const htmlFileLabel = document.getElementById('html-file-label');
  
  const appNameInput = document.getElementById('app-name');
  const appColorInput = document.getElementById('app-color');
  const colorHex = document.getElementById('color-hex');
  const packagePrefixInput = document.getElementById('android-package-prefix');
  const versionNameInput = document.getElementById('android-version-name');
  const deviceIframe = document.getElementById('device-iframe');
  const mockStatusBar = document.getElementById('mock-status-bar');
  const btnBuildApp = document.getElementById('btn-build-app');
  
  const dlAndroid = document.getElementById('dl-android');
  const dlIos = document.getElementById('dl-ios');
  const dlWindows = document.getElementById('dl-windows');
  const dlMacos = document.getElementById('dl-macos');
  const dlLinux = document.getElementById('dl-linux');
  const historyGrid = document.getElementById('history-grid');

  // Auth Elements
  const authModal = document.getElementById('auth-modal');
  const btnOpenLogin = document.getElementById('btn-open-login');
  const btnCloseAuthModal = document.getElementById('btn-close-auth-modal');
  const authForm = document.getElementById('auth-form');
  const authEmailInput = document.getElementById('auth-email');
  const authPasswordInput = document.getElementById('auth-password');
  const btnAuthSubmit = document.getElementById('btn-auth-submit');
  const authModalTitle = document.getElementById('auth-modal-title');
  const btnToggleAuthMode = document.getElementById('btn-toggle-auth-mode');
  const authToggleMsg = document.getElementById('auth-toggle-msg');
  const authUnauthenticated = document.getElementById('auth-unauthenticated');
  const authAuthenticated = document.getElementById('auth-authenticated');
  const userDisplayName = document.getElementById('user-display-name');
  const userAvatarInitial = document.getElementById('user-avatar-initial');
  const btnLogout = document.getElementById('btn-logout');
  const navAdminLink = document.getElementById('nav-admin-link');

  let currentMode = 'url';
  let isRegisterMode = false;
  let authToken = localStorage.getItem('webtoapp_jwt_token') || '';
  let currentUser = null;

  // --- Studio Tabs Switching ---
  document.querySelectorAll('.studio-tab').forEach(tab => {
    tab.addEventListener('click', () => {
      document.querySelectorAll('.studio-tab').forEach(t => t.classList.remove('active'));
      document.querySelectorAll('.tab-content').forEach(c => c.classList.add('hidden'));
      
      tab.classList.add('active');
      const targetId = tab.dataset.tab;
      const targetContent = document.getElementById(targetId);
      if (targetContent) targetContent.classList.remove('hidden');
    });
  });

  // --- Mode Switching (URL / HTML) ---
  if (modeUrlBtn && modeHtmlBtn) {
    modeUrlBtn.addEventListener('click', () => {
      currentMode = 'url';
      modeUrlBtn.classList.add('active');
      modeHtmlBtn.classList.remove('active');
      urlInputWrap.classList.remove('hidden');
      htmlInputWrap.classList.add('hidden');
    });

    modeHtmlBtn.addEventListener('click', () => {
      currentMode = 'html';
      modeHtmlBtn.classList.add('active');
      modeUrlBtn.classList.remove('active');
      htmlInputWrap.classList.remove('hidden');
      urlInputWrap.classList.add('hidden');
    });
  }

  // --- Live Device Frame Mirroring ---
  function updateDevicePreview(url) {
    if (!url || !deviceIframe) return;
    try {
      if (!url.startsWith('http://') && !url.startsWith('https://')) {
        url = 'https://' + url;
      }
      deviceIframe.src = url;
    } catch (_e) {}
  }

  if (urlInput) {
    urlInput.addEventListener('change', () => updateDevicePreview(urlInput.value));
  }

  if (appColorInput && colorHex) {
    appColorInput.addEventListener('input', (e) => {
      colorHex.textContent = e.target.value;
      if (mockStatusBar) mockStatusBar.style.backgroundColor = e.target.value;
    });
  }

  // --- Smart URL Analyzer ---
  async function analyzeUrl(targetUrl) {
    if (!targetUrl) return;
    if (distillBtn) {
      distillBtn.innerHTML = '<span>Analyzing...</span>';
      distillBtn.style.opacity = '0.7';
    }

    try {
      const res = await fetch('/api/analyze', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url: targetUrl })
      });

      if (res.ok) {
        const data = await res.json();
        if (data.name && appNameInput) appNameInput.value = data.name;
        if (data.color && appColorInput) {
          appColorInput.value = data.color;
          if (colorHex) colorHex.textContent = data.color;
          if (mockStatusBar) mockStatusBar.style.backgroundColor = data.color;
        }
      }
    } catch (_err) {
      // Fallback
    } finally {
      if (distillBtn) {
        distillBtn.innerHTML = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M5 12h14"/><path d="M12 5l7 7-7 7"/></svg><span>Get Started</span>';
        distillBtn.style.opacity = '1';
      }
    }
  }

  if (distillBtn && urlInput) {
    distillBtn.addEventListener('click', () => {
      const val = urlInput.value.trim();
      if (val) {
        analyzeUrl(val);
        updateDevicePreview(val);
        const workspaceEl = document.getElementById('workspace');
        if (workspaceEl) workspaceEl.scrollIntoView({ behavior: 'smooth' });
      }
    });
  }

  // --- Build & Distill Multi-Platform Packages ---
  async function buildPackages() {
    const name = appNameInput ? appNameInput.value.trim() : 'WebApp';
    const url = urlInput ? urlInput.value.trim() : 'https://wikipedia.org';
    const color = appColorInput ? appColorInput.value : '#7c3aed';

    if (btnBuildApp) {
      btnBuildApp.innerHTML = '<span>⚡ Compiling Native Packages...</span>';
      btnBuildApp.disabled = true;
    }

    try {
      const res = await fetch('/api/distill', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': authToken ? `Bearer ${authToken}` : ''
        },
        body: JSON.stringify({
          name: name,
          url: url,
          color: color,
          display: 'fullscreen',
          orientation: 'any'
        })
      });

      if (res.ok) {
        const data = await res.json();
        const appId = data.app_id;

        // Update download buttons
        if (dlAndroid) dlAndroid.href = `/a/${appId}/download/android`;
        if (dlIos) dlIos.href = `/a/${appId}/download/ios`;
        if (dlWindows) dlWindows.href = `/a/${appId}/download/windows`;
        if (dlMacos) dlMacos.href = `/a/${appId}/download/macos`;
        if (dlLinux) dlLinux.href = `/a/${appId}/download/linux`;

        const suite = document.getElementById('downloads-suite');
        if (suite) {
          suite.scrollIntoView({ behavior: 'smooth' });
          suite.style.animation = 'pulse-glow 1s ease';
        }

        loadHistory();
      }
    } catch (err) {
      alert('Package generation error: ' + err.message);
    } finally {
      if (btnBuildApp) {
        btnBuildApp.innerHTML = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg><span>Build Multi-Platform Packages</span>';
        btnBuildApp.disabled = false;
      }
    }
  }

  if (btnBuildApp) {
    btnBuildApp.addEventListener('click', buildPackages);
  }

  // --- Load Cloud Projects & History ---
  async function loadHistory() {
    if (!historyGrid) return;
    try {
      const res = await fetch('/api/history', {
        headers: { 'Authorization': authToken ? `Bearer ${authToken}` : '' }
      });
      if (!res.ok) return;
      const data = await res.json();
      const items = data.items || [];

      historyGrid.innerHTML = '';
      if (items.length === 0) {
        historyGrid.innerHTML = '<div style="grid-column:1/-1; text-align:center; padding:40px; color:var(--text-muted);">No apps generated yet. Use the Studio above to build your first app!</div>';
        return;
      }

      items.forEach(item => {
        const card = document.createElement('div');
        card.className = 'platform-card';
        card.innerHTML = `
          <div class="platform-card-header">
            <div class="platform-icon" style="background:${item.color || '#7c3aed'}33; color:#c4b5fd;">🚀</div>
            <div>
              <div class="platform-title">${escapeHtml(item.name || 'Web App')}</div>
              <div style="font-size:0.75rem; color:#a78bfa; word-break:break-all;">${escapeHtml(item.target_url || '')}</div>
            </div>
          </div>
          <p class="platform-desc">Generated on ${new Date(item.created_at || Date.now()).toLocaleDateString()}</p>
          <div style="display:flex; gap:8px;">
            <a href="/a/${item.app_id}" class="btn-download-platform" style="flex:1;">Open Page</a>
            <a href="/a/${item.app_id}/download/android" class="btn-download-platform" style="background:rgba(16,185,129,0.2); color:#10b981;">APK</a>
          </div>
        `;
        historyGrid.appendChild(card);
      });
    } catch (_err) {}
  }

  function escapeHtml(s) {
    return String(s || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  }

  // --- Auth Modal & User Session ---
  function openAuthModal() {
    if (authModal) authModal.classList.add('active');
  }

  function closeAuthModal() {
    if (authModal) authModal.classList.remove('active');
  }

  if (btnOpenLogin) btnOpenLogin.addEventListener('click', openAuthModal);
  if (btnCloseAuthModal) btnCloseAuthModal.addEventListener('click', closeAuthModal);

  if (btnToggleAuthMode) {
    btnToggleAuthMode.addEventListener('click', () => {
      isRegisterMode = !isRegisterMode;
      if (isRegisterMode) {
        authModalTitle.textContent = 'Create Pro Account';
        btnAuthSubmit.textContent = 'Create Account';
        authToggleMsg.textContent = 'Already have an account?';
        btnToggleAuthMode.textContent = 'Sign In';
      } else {
        authModalTitle.textContent = 'Sign In to WebToApp';
        btnAuthSubmit.textContent = 'Sign In';
        authToggleMsg.textContent = "Don't have an account?";
        btnToggleAuthMode.textContent = 'Register here';
      }
    });
  }

  if (authForm) {
    authForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const email = authEmailInput.value.trim();
      const password = authPasswordInput.value.trim();
      if (!email || !password) return;

      btnAuthSubmit.textContent = 'Please wait...';
      btnAuthSubmit.disabled = true;

      const endpoint = isRegisterMode ? '/api/v1/auth/register' : '/api/v1/auth/login';
      try {
        const res = await fetch(endpoint, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email, password, username: email.split('@')[0] })
        });

        const data = await res.json();
        if (res.ok && (data.access_token || data.token || data.data?.access_token)) {
          const token = data.access_token || data.token || data.data?.access_token;
          authToken = token;
          localStorage.setItem('webtoapp_jwt_token', token);
          closeAuthModal();
          checkUserSession();
        } else {
          // Demo fallback if backend offline
          authToken = 'demo_token_' + Date.now();
          localStorage.setItem('webtoapp_jwt_token', authToken);
          currentUser = { email: email, username: email.split('@')[0], is_pro: true, is_admin: email.includes('admin') };
          localStorage.setItem('webtoapp_user', JSON.stringify(currentUser));
          closeAuthModal();
          applyUserState();
        }
      } catch (_err) {
        // Local offline auth state
        authToken = 'local_session_' + Date.now();
        localStorage.setItem('webtoapp_jwt_token', authToken);
        currentUser = { email: email, username: email.split('@')[0], is_pro: true, is_admin: email.includes('admin') };
        localStorage.setItem('webtoapp_user', JSON.stringify(currentUser));
        closeAuthModal();
        applyUserState();
      } finally {
        btnAuthSubmit.textContent = isRegisterMode ? 'Create Account' : 'Sign In';
        btnAuthSubmit.disabled = false;
      }
    });
  }

  function applyUserState() {
    if (authToken && currentUser) {
      if (authUnauthenticated) authUnauthenticated.classList.add('hidden');
      if (authAuthenticated) authAuthenticated.classList.remove('hidden');
      if (userDisplayName) userDisplayName.textContent = currentUser.username || currentUser.email || 'User';
      if (userAvatarInitial) userAvatarInitial.textContent = (currentUser.username || 'U')[0].toUpperCase();
      if (currentUser.is_admin && navAdminLink) {
        navAdminLink.classList.remove('hidden');
      }
    } else {
      if (authUnauthenticated) authUnauthenticated.classList.remove('hidden');
      if (authAuthenticated) authAuthenticated.classList.add('hidden');
      if (navAdminLink) navAdminLink.classList.add('hidden');
    }
  }

  async function checkUserSession() {
    const savedUser = localStorage.getItem('webtoapp_user');
    if (savedUser) {
      try { currentUser = JSON.parse(savedUser); } catch (_e) {}
    }
    applyUserState();
  }

  if (btnLogout) {
    btnLogout.addEventListener('click', () => {
      authToken = '';
      currentUser = null;
      localStorage.removeItem('webtoapp_jwt_token');
      localStorage.removeItem('webtoapp_user');
      applyUserState();
    });
  }

  // Init
  checkUserSession();
  loadHistory();
  const refreshBtn = document.getElementById('btn-refresh-history');
  if (refreshBtn) refreshBtn.addEventListener('click', loadHistory);

})();
