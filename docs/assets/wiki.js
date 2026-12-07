(function () {
  const REPO_API = 'https://api.github.com/repos/ridhozahrann/nextdns-configurator/releases/latest';
  const STORAGE_THEME = 'ndc_wiki_theme';
  const STORAGE_LANG = 'ndc_wiki_lang';

  const html = document.documentElement;
  const themeBtn = document.getElementById('themeToggle');
  const langBtn = document.getElementById('langToggle');
  const menuBtn = document.getElementById('menuToggle');
  const sidebar = document.getElementById('wikiSidebar');
  const sidebarBackdrop = document.getElementById('sidebarBackdrop');

  // 1. Theme
  function applyTheme(theme) {
    html.setAttribute('data-theme', theme);
    localStorage.setItem(STORAGE_THEME, theme);
    if (themeBtn) {
      themeBtn.textContent = theme === 'light' ? '🌙' : '☀️';
      themeBtn.setAttribute('aria-label', theme === 'light' ? 'Switch to dark mode' : 'Switch to light mode');
    }
  }
  const savedTheme = localStorage.getItem(STORAGE_THEME) || 'dark';
  applyTheme(savedTheme);
  if (themeBtn) {
    themeBtn.addEventListener('click', function () {
      const next = html.getAttribute('data-theme') === 'light' ? 'dark' : 'light';
      applyTheme(next);
    });
  }

  // 2. Bilingual (EN / ID)
  function applyLang(lang) {
    html.setAttribute('lang', lang);
    localStorage.setItem(STORAGE_LANG, lang);
    document.querySelectorAll('[data-en][data-id]').forEach(function (el) {
      const val = lang === 'id' ? el.getAttribute('data-id') : el.getAttribute('data-en');
      if (val !== null) {
        if (el.tagName === 'INPUT') {
          el.setAttribute('placeholder', val);
        } else {
          el.innerHTML = val;
        }
      }
    });
    if (langBtn) {
      langBtn.textContent = lang === 'id' ? 'EN' : 'ID';
    }
  }
  const savedLang = localStorage.getItem(STORAGE_LANG) || 'en';
  applyLang(savedLang);
  if (langBtn) {
    langBtn.addEventListener('click', function () {
      const next = html.getAttribute('lang') === 'id' ? 'en' : 'id';
      applyLang(next);
    });
  }

  // 3. Mobile sidebar drawer
  function toggleSidebar(open) {
    if (!sidebar || !sidebarBackdrop) return;
    sidebar.classList.toggle('open', open);
    sidebarBackdrop.classList.toggle('open', open);
  }
  if (menuBtn) {
    menuBtn.addEventListener('click', function () {
      toggleSidebar(!sidebar.classList.contains('open'));
    });
  }
  if (sidebarBackdrop) {
    sidebarBackdrop.addEventListener('click', function () {
      toggleSidebar(false);
    });
  }
  document.querySelectorAll('.sidebar-link').forEach(function (link) {
    link.addEventListener('click', function () {
      toggleSidebar(false);
    });
  });

  // 4. Scroll spy
  const sections = Array.from(document.querySelectorAll('.wiki-section, #overview'));
  const navLinks = Array.from(document.querySelectorAll('.sidebar-link'));
  function updateActiveNav() {
    let currentId = 'overview';
    const scrollPos = window.scrollY + 120;
    for (const sec of sections) {
      if (sec.offsetTop <= scrollPos) {
        currentId = sec.id;
      }
    }
    navLinks.forEach(function (link) {
      const href = link.getAttribute('href');
      link.classList.toggle('active', href === '#' + currentId);
    });
  }
  window.addEventListener('scroll', updateActiveNav, { passive: true });
  updateActiveNav();

  // 5. Copy buttons
  document.querySelectorAll('.copy-btn').forEach(function (btn) {
    btn.addEventListener('click', function () {
      const pre = btn.closest('.code-block')?.querySelector('pre');
      if (!pre || !navigator.clipboard) return;
      navigator.clipboard.writeText(pre.textContent.trim()).then(function () {
        const orig = btn.textContent;
        btn.textContent = 'Copied!';
        setTimeout(function () { btn.textContent = orig; }, 1400);
      });
    });
  });

  // 6. Search modal
  const searchModal = document.getElementById('searchModal');
  const searchTrigger = document.getElementById('searchTrigger');
  const searchInput = document.getElementById('wikiSearchInput');
  const searchResults = document.getElementById('wikiSearchResults');

  const searchIndex = [];
  document.querySelectorAll('.wiki-section[id], #overview').forEach(function (sec) {
    const titleEl = sec.querySelector('h1, h2');
    const title = titleEl ? titleEl.textContent.trim() : sec.id;
    const body = sec.textContent.replace(/\s+/g, ' ').trim().slice(0, 260);
    searchIndex.push({ id: sec.id, title: title, preview: body });
  });
  document.querySelectorAll('.wiki-section h3[id], .faq-item[id]').forEach(function (sub) {
    const label = sub.querySelector('summary') ? sub.querySelector('summary').textContent.trim() : sub.textContent.trim();
    searchIndex.push({ id: sub.id, title: label, preview: sub.textContent.replace(/\s+/g, ' ').trim().slice(0, 180) });
  });

  function renderSearchHits(query) {
    if (!searchResults) return;
    const q = (query || '').trim().toLowerCase();
    const hits = q
      ? searchIndex.filter(function (item) {
          return item.title.toLowerCase().includes(q) || item.preview.toLowerCase().includes(q);
        })
      : searchIndex.slice(0, 7);

    if (hits.length === 0) {
      searchResults.innerHTML = '<div style="padding:16px;color:var(--muted);font-size:14px;">No matching wiki sections found.</div>';
      return;
    }

    searchResults.innerHTML = hits.slice(0, 10).map(function (hit) {
      const cleanSub = hit.preview.slice(0, 110).replace(/</g, '&lt;') + '...';
      const cleanTitle = hit.title.replace(/</g, '&lt;');
      return '<button type="button" class="search-hit" data-target="' + hit.id + '">' +
        '<span class="search-hit-title">' + cleanTitle + '</span>' +
        '<span class="search-hit-sub">' + cleanSub + '</span>' +
        '</button>';
    }).join('');

    searchResults.querySelectorAll('.search-hit').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const targetId = btn.getAttribute('data-target');
        closeSearch();
        const el = document.getElementById(targetId);
        if (el) {
          if (el.classList.contains('faq-item')) el.open = true;
          el.scrollIntoView({ behavior: 'smooth' });
        }
      });
    });
  }

  function openSearch() {
    if (!searchModal) return;
    searchModal.classList.add('open');
    renderSearchHits(searchInput ? searchInput.value : '');
    if (searchInput) {
      searchInput.focus();
      searchInput.select();
    }
  }
  function closeSearch() {
    if (searchModal) searchModal.classList.remove('open');
  }
  if (searchTrigger) searchTrigger.addEventListener('click', openSearch);
  if (searchModal) {
    searchModal.addEventListener('click', function (e) {
      if (e.target === searchModal) closeSearch();
    });
  }
  if (searchInput) {
    searchInput.addEventListener('input', function () {
      renderSearchHits(searchInput.value);
    });
  }

  // 7. Lightbox
  const lightbox = document.getElementById('lightbox');
  const lightboxImg = document.getElementById('lightboxImg');
  const lightboxCaption = document.getElementById('lightboxCaption');
  const lightboxPrev = document.getElementById('lightboxPrev');
  const lightboxNext = document.getElementById('lightboxNext');
  const lightboxClose = document.getElementById('lightboxClose');
  const shotCards = Array.from(document.querySelectorAll('.shot-card'));
  let activeShotIndex = 0;

  function showLightbox(index) {
    if (!lightbox || shotCards.length === 0) return;
    activeShotIndex = (index + shotCards.length) % shotCards.length;
    const card = shotCards[activeShotIndex];
    const img = card.querySelector('img');
    const cap = card.querySelector('.shot-caption');
    if (lightboxImg && img) lightboxImg.src = img.getAttribute('src');
    if (lightboxCaption && cap) lightboxCaption.textContent = cap.textContent;
    lightbox.classList.add('open');
  }
  function closeLightbox() {
    if (lightbox) lightbox.classList.remove('open');
  }

  shotCards.forEach(function (card, idx) {
    card.addEventListener('click', function () { showLightbox(idx); });
  });
  if (lightboxPrev) lightboxPrev.addEventListener('click', function () { showLightbox(activeShotIndex - 1); });
  if (lightboxNext) lightboxNext.addEventListener('click', function () { showLightbox(activeShotIndex + 1); });
  if (lightboxClose) lightboxClose.addEventListener('click', closeLightbox);
  if (lightbox) {
    lightbox.addEventListener('click', function (e) {
      if (e.target === lightbox) closeLightbox();
    });
  }

  document.addEventListener('keydown', function (e) {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      openSearch();
    } else if (e.key === '/' && document.activeElement.tagName !== 'INPUT') {
      e.preventDefault();
      openSearch();
    } else if (e.key === 'Escape') {
      closeSearch();
      closeLightbox();
      toggleSidebar(false);
    } else if (lightbox && lightbox.classList.contains('open')) {
      if (e.key === 'ArrowLeft') showLightbox(activeShotIndex - 1);
      if (e.key === 'ArrowRight') showLightbox(activeShotIndex + 1);
    }
  });

  // 8. Live latest GitHub Release fetch
  fetch(REPO_API, { headers: { Accept: 'application/vnd.github+json' } })
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (data) {
      if (!data || !data.tag_name) return;
      const versionPill = document.getElementById('navVersionPill');
      if (versionPill) versionPill.textContent = data.tag_name;

      const apkAsset = (data.assets || []).find(function (a) { return a.name && a.name.endsWith('.apk'); });
      const shaAsset = (data.assets || []).find(function (a) { return a.name && a.name.endsWith('.sha256'); });
      const dlBtn = document.getElementById('heroDownloadBtn');
      const dlLabel = document.getElementById('heroDownloadVersion');
      const shaLink = document.getElementById('shaChecksumLink');

      if (apkAsset && dlBtn) {
        dlBtn.href = apkAsset.browser_download_url;
        const sizeMb = (apkAsset.size / (1000 * 1000)).toFixed(2);
        if (dlLabel) dlLabel.textContent = data.tag_name + ' · ' + sizeMb + ' MB';
        const metricApk = document.getElementById('metricApkSize');
        if (metricApk) metricApk.textContent = '~' + sizeMb + ' MB';
      }
      if (shaAsset && shaLink) {
        shaLink.href = shaAsset.browser_download_url;
      }
    })
    .catch(function () {
      // Keep default fallback labels cleanly
    });
})();
