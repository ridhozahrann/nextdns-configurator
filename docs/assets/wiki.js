(function () {
  const REPO_API = 'https://api.github.com/repos/ridhozahrann/nextdns-configurator/releases/latest';
  const STORAGE_THEME = 'ndc_wiki_theme';
  const STORAGE_LANG = 'ndc_wiki_lang';

  const PAGES = [
    { id: 'overview', en: 'Overview', idText: 'Ringkasan' },
    { id: 'setup', en: 'Installation & Private DNS', idText: 'Instalasi & Private DNS' },
    { id: 'guides', en: 'Reference Guides', idText: 'Panduan Referensi' },
    { id: 'features', en: 'Features & Controls', idText: 'Fitur & Kontrol' },
    { id: 'security', en: 'Security & Privacy', idText: 'Keamanan & Privasi' },
    { id: 'faq', en: 'Troubleshooting & FAQ', idText: 'Pemecahan Masalah & FAQ' },
    { id: 'build', en: 'Build & Credits', idText: 'Build & Kredit' },
  ];

  const html = document.documentElement;
  const themeBtn = document.getElementById('themeToggle');
  const iconSun = document.getElementById('iconSun');
  const iconMoon = document.getElementById('iconMoon');
  const langButtons = Array.from(document.querySelectorAll('.lang-opt'));
  const menuBtn = document.getElementById('menuToggle');
  const sidebar = document.getElementById('wikiSidebar');
  const sidebarBackdrop = document.getElementById('sidebarBackdrop');
  const tocList = document.getElementById('tocList');
  const pagerPrev = document.getElementById('pagerPrev');
  const pagerNext = document.getElementById('pagerNext');

  let currentPageId = 'overview';

  function getLang() {
    return html.getAttribute('lang') === 'id' ? 'id' : 'en';
  }

  // 1. Theme
  function applyTheme(theme) {
    html.setAttribute('data-theme', theme);
    localStorage.setItem(STORAGE_THEME, theme);
    if (iconSun && iconMoon) {
      const isLight = theme === 'light';
      iconSun.style.display = isLight ? 'none' : 'block';
      iconMoon.style.display = isLight ? 'block' : 'none';
    }
    if (themeBtn) {
      themeBtn.setAttribute('aria-label', theme === 'light' ? 'Switch to dark mode' : 'Switch to light mode');
    }
  }
  applyTheme(localStorage.getItem(STORAGE_THEME) || 'dark');
  if (themeBtn) {
    themeBtn.addEventListener('click', function () {
      applyTheme(html.getAttribute('data-theme') === 'light' ? 'dark' : 'light');
    });
  }

  // 2. Bilingual
  function applyLang(lang) {
    html.setAttribute('lang', lang);
    localStorage.setItem(STORAGE_LANG, lang);
    document.querySelectorAll('[data-en][data-id]').forEach(function (el) {
      const val = lang === 'id' ? el.getAttribute('data-id') : el.getAttribute('data-en');
      if (val === null) return;
      if (el.tagName === 'INPUT') {
        el.setAttribute('placeholder', val);
      } else {
        el.innerHTML = val;
      }
    });
    langButtons.forEach(function (btn) {
      btn.classList.toggle('active', btn.getAttribute('data-lang') === lang);
    });
    buildToc(currentPageId);
    updatePager(currentPageId);
  }
  applyLang(localStorage.getItem(STORAGE_LANG) || 'en');
  langButtons.forEach(function (btn) {
    btn.addEventListener('click', function () {
      applyLang(btn.getAttribute('data-lang'));
    });
  });

  // 3. Mobile drawer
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

  // 4. Multi-page Wiki Router
  function resolveRoute(rawHash) {
    const clean = (rawHash || '#overview').replace(/^#/, '');
    if (PAGES.some(function (p) { return p.id === clean; })) {
      return { pageId: clean, targetId: null };
    }
    const targetEl = clean ? document.getElementById(clean) : null;
    const ownerPage = targetEl ? targetEl.closest('.wiki-page') : null;
    if (ownerPage) {
      return { pageId: ownerPage.getAttribute('data-page'), targetId: clean };
    }
    return { pageId: 'overview', targetId: null };
  }

  function updatePager(pageId) {
    const idx = PAGES.findIndex(function (p) { return p.id === pageId; });
    const lang = getLang();
    const prev = idx > 0 ? PAGES[idx - 1] : null;
    const next = idx >= 0 && idx < PAGES.length - 1 ? PAGES[idx + 1] : null;

    if (pagerPrev) {
      if (prev) {
        pagerPrev.classList.remove('hidden');
        pagerPrev.href = '#' + prev.id;
        pagerPrev.querySelector('.pager-dir').textContent = lang === 'id' ? 'Sebelumnya' : 'Previous';
        pagerPrev.querySelector('.pager-title').textContent = lang === 'id' ? prev.idText : prev.en;
      } else {
        pagerPrev.classList.add('hidden');
      }
    }
    if (pagerNext) {
      if (next) {
        pagerNext.classList.remove('hidden');
        pagerNext.href = '#' + next.id;
        pagerNext.querySelector('.pager-dir').textContent = lang === 'id' ? 'Berikutnya' : 'Next';
        pagerNext.querySelector('.pager-title').textContent = lang === 'id' ? next.idText : next.en;
      } else {
        pagerNext.classList.add('hidden');
      }
    }
  }

  function buildToc(pageId) {
    if (!tocList) return;
    const pageEl = document.querySelector('.wiki-page[data-page="' + pageId + '"]');
    if (!pageEl) {
      tocList.innerHTML = '';
      return;
    }
    const headings = Array.from(pageEl.querySelectorAll('h2[id], h3[id]'));
    tocList.innerHTML = headings.map(function (h, i) {
      const cls = h.tagName === 'H3' ? 'toc-link sub' : 'toc-link';
      const activeCls = i === 0 ? ' active' : '';
      return '<li><a class="' + cls + activeCls + '" href="#' + h.id + '">' + h.textContent.trim() + '</a></li>';
    }).join('');
  }

  function navigateTo(rawHash, pushState) {
    const route = resolveRoute(rawHash);
    currentPageId = route.pageId;

    document.querySelectorAll('.wiki-page').forEach(function (sec) {
      sec.classList.toggle('active', sec.getAttribute('data-page') === currentPageId);
    });
    document.querySelectorAll('.nav-link').forEach(function (link) {
      link.classList.toggle('active', link.getAttribute('href') === '#' + currentPageId);
    });

    buildToc(currentPageId);
    updatePager(currentPageId);
    toggleSidebar(false);

    if (pushState) {
      history.replaceState(null, '', rawHash);
    }

    if (route.targetId) {
      const el = document.getElementById(route.targetId);
      if (el) {
        if (el.classList.contains('faq-item')) el.open = true;
        setTimeout(function () { el.scrollIntoView({ behavior: 'smooth' }); }, 20);
        return;
      }
    }
    window.scrollTo({ top: 0, behavior: 'auto' });
  }

  window.addEventListener('hashchange', function () {
    navigateTo(window.location.hash, false);
  });

  document.addEventListener('click', function (e) {
    const anchor = e.target.closest('a[href^="#"]');
    if (!anchor) return;
    const href = anchor.getAttribute('href');
    if (!href || href === '#') return;
    e.preventDefault();
    navigateTo(href, true);
  });

  // Scroll spy for right TOC
  window.addEventListener('scroll', function () {
    if (!tocList) return;
    const links = Array.from(tocList.querySelectorAll('.toc-link'));
    if (links.length === 0) return;
    let activeHref = links[0].getAttribute('href');
    const y = window.scrollY + 110;
    links.forEach(function (link) {
      const target = document.getElementById(link.getAttribute('href').slice(1));
      if (target && target.offsetTop <= y) {
        activeHref = link.getAttribute('href');
      }
    });
    links.forEach(function (link) {
      link.classList.toggle('active', link.getAttribute('href') === activeHref);
    });
  }, { passive: true });

  // Initialize route
  navigateTo(window.location.hash || '#overview', false);

  // 5. Copy buttons
  document.querySelectorAll('.copy-btn').forEach(function (btn) {
    btn.addEventListener('click', function () {
      const pre = btn.closest('.code-block')?.querySelector('pre');
      if (!pre || !navigator.clipboard) return;
      navigator.clipboard.writeText(pre.textContent.trim()).then(function () {
        const label = btn.querySelector('.copy-text');
        if (!label) return;
        const orig = label.textContent;
        label.textContent = getLang() === 'id' ? 'Disalin' : 'Copied';
        setTimeout(function () { label.textContent = orig; }, 1400);
      });
    });
  });

  // 6. Cross-page Search Modal
  const searchModal = document.getElementById('searchModal');
  const searchTrigger = document.getElementById('searchTrigger');
  const searchInput = document.getElementById('wikiSearchInput');
  const searchResults = document.getElementById('wikiSearchResults');

  function buildSearchIndex() {
    const lang = getLang();
    const index = [];
    PAGES.forEach(function (p) {
      const pageEl = document.querySelector('.wiki-page[data-page="' + p.id + '"]');
      if (!pageEl) return;
      const pageName = lang === 'id' ? p.idText : p.en;
      const h1 = pageEl.querySelector('h1');
      index.push({
        hash: '#' + p.id,
        pageLabel: pageName,
        title: h1 ? h1.textContent.trim() : pageName,
        preview: pageEl.textContent.replace(/\s+/g, ' ').trim().slice(0, 220),
      });
      pageEl.querySelectorAll('h2[id], h3[id], details.faq-item[id]').forEach(function (node) {
        const headingText = node.querySelector('summary')
          ? node.querySelector('summary').textContent.trim()
          : node.textContent.trim();
        index.push({
          hash: '#' + node.id,
          pageLabel: pageName,
          title: headingText,
          preview: node.textContent.replace(/\s+/g, ' ').trim().slice(0, 140),
        });
      });
    });
    return index;
  }

  function renderSearchHits(query) {
    if (!searchResults) return;
    const items = buildSearchIndex();
    const q = (query || '').trim().toLowerCase();
    const hits = q
      ? items.filter(function (i) {
          return i.title.toLowerCase().includes(q) || i.preview.toLowerCase().includes(q);
        })
      : items.slice(0, 7);

    if (hits.length === 0) {
      const emptyMsg = getLang() === 'id' ? 'Tidak ditemukan hasil yang cocok.' : 'No matching wiki topics found.';
      searchResults.innerHTML = '<div style="padding:14px;color:var(--muted);font-size:13px;">' + emptyMsg + '</div>';
      return;
    }

    searchResults.innerHTML = hits.slice(0, 10).map(function (hit) {
      return '<button type="button" class="search-hit" data-hash="' + hit.hash + '">' +
        '<div><span class="search-hit-page">' + hit.pageLabel + '</span><span class="search-hit-title">' + hit.title.replace(/</g, '&lt;') + '</span></div>' +
        '<span class="search-hit-sub">' + hit.preview.slice(0, 105).replace(/</g, '&lt;') + '...</span>' +
        '</button>';
    }).join('');

    searchResults.querySelectorAll('.search-hit').forEach(function (btn) {
      btn.addEventListener('click', function () {
        const targetHash = btn.getAttribute('data-hash');
        closeSearch();
        navigateTo(targetHash, true);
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
  const shotCards = Array.from(document.querySelectorAll('.shot-thumb'));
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

  // 8. Live Release Fetch
  fetch(REPO_API, { headers: { Accept: 'application/vnd.github+json' } })
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (data) {
      if (!data || !data.tag_name) return;
      const apkAsset = (data.assets || []).find(function (a) { return a.name && a.name.endsWith('.apk'); });
      const shaAsset = (data.assets || []).find(function (a) { return a.name && a.name.endsWith('.sha256'); });
      const dlBtn = document.getElementById('heroDownloadBtn');
      const dlVer = document.getElementById('heroDownloadVersion');
      const shaLink = document.getElementById('shaChecksumLink');
      const metaVer = document.getElementById('metaReleaseText');

      if (apkAsset && dlBtn) {
        dlBtn.href = apkAsset.browser_download_url;
        const sizeMb = (apkAsset.size / (1000 * 1000)).toFixed(2);
        if (dlVer) dlVer.textContent = data.tag_name;
        if (metaVer) metaVer.textContent = data.tag_name + ' (' + sizeMb + ' MB APK)';
      }
      if (shaAsset && shaLink) {
        shaLink.href = shaAsset.browser_download_url;
      }
    })
    .catch(function () {
      // Fallback already populated
    });
})();
