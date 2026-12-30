(function () {
  'use strict';

  var root = document.documentElement;
  var motionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');
  var reduceMotion = motionQuery.matches;
  function t(key) {
    return window.SvartifossI18n ? window.SvartifossI18n.t(key) : key;
  }
  function scrollBehavior() { return reduceMotion ? 'instant' : 'smooth'; }
  function onMediaChange(query, callback) {
    if (query.addEventListener) query.addEventListener('change', callback);
    else query.addListener(callback);
  }

  // ---- Theme: dark by default (the app's own look), light on request, remembered per browser. ----
  var themeColor = document.querySelector('meta[name="theme-color"]');
  function applyTheme(theme) {
    root.setAttribute('data-theme', theme);
    if (themeColor) themeColor.setAttribute('content', theme === 'light' ? '#f5faf7' : '#0e1211');
    document.querySelectorAll('[data-theme-toggle]').forEach(function (button) {
      button.setAttribute('aria-pressed', String(theme === 'light'));
    });
  }
  applyTheme(root.getAttribute('data-theme') === 'light' ? 'light' : 'dark');
  document.querySelectorAll('[data-theme-toggle]').forEach(function (button) {
    button.addEventListener('click', function () {
      var next = root.getAttribute('data-theme') === 'light' ? 'dark' : 'light';
      applyTheme(next);
      try { window.localStorage.setItem('svartifoss-theme', next); } catch (ignore) {}
    });
  });

  // ---- Language: the drawer carries a second picker that drives the one languages.js listens to. ----
  var languageSelect = document.getElementById('language-select');
  var drawerLanguage = document.getElementById('drawer-language-select');
  if (languageSelect && drawerLanguage) {
    drawerLanguage.value = languageSelect.value;
    drawerLanguage.addEventListener('change', function () {
      languageSelect.value = drawerLanguage.value;
      languageSelect.dispatchEvent(new Event('change'));
    });
  }

  // ---- Material ripple on buttons, tabs and links that look like buttons. ----
  document.addEventListener('pointerdown', function (event) {
    if (reduceMotion || event.button !== 0) return;
    var host = event.target.closest('.btn, .icon-btn, .nav-link, .drawer-link, .tab, .chip-link, .film-nav');
    if (!host || host.disabled) return;
    var rect = host.getBoundingClientRect();
    var size = Math.max(rect.width, rect.height) * 2.2;
    var ripple = document.createElement('span');
    ripple.className = 'ripple';
    ripple.style.width = ripple.style.height = size + 'px';
    ripple.style.left = (event.clientX - rect.left - size / 2) + 'px';
    ripple.style.top = (event.clientY - rect.top - size / 2) + 'px';
    if (window.getComputedStyle(host).position === 'static') host.style.position = 'relative';
    host.style.overflow = 'hidden';
    host.appendChild(ripple);
    ripple.addEventListener('animationend', function () { ripple.remove(); });
  });

  // ---- Navigation drawer (modal on narrow screens). ----
  var drawer = document.getElementById('drawer');
  var menuButton = document.querySelector('.menu-btn');
  var drawerClose = drawer && drawer.querySelector('.drawer-close');
  function openDrawer() {
    if (!drawer || drawer.open) return;
    if (drawerLanguage && languageSelect) drawerLanguage.value = languageSelect.value;
    if (typeof drawer.showModal === 'function') drawer.showModal();
    else drawer.setAttribute('open', '');
    if (menuButton) menuButton.setAttribute('aria-expanded', 'true');
  }
  function closeDrawer() {
    if (!drawer || !drawer.open) return;
    if (typeof drawer.close === 'function') drawer.close();
    else drawer.removeAttribute('open');
  }
  if (drawer && menuButton) {
    menuButton.addEventListener('click', openDrawer);
    if (drawerClose) drawerClose.addEventListener('click', closeDrawer);
    drawer.addEventListener('close', function () { menuButton.setAttribute('aria-expanded', 'false'); });
    drawer.addEventListener('click', function (event) {
      // A click on the backdrop lands on the dialog element itself.
      if (event.target === drawer) closeDrawer();
    });
    drawer.querySelectorAll('[data-drawer-link]').forEach(function (link) {
      link.addEventListener('click', function () {
        closeDrawer();
        var target = document.getElementById(link.getAttribute('href').slice(1));
        if (target) {
          if (!target.hasAttribute('tabindex')) target.setAttribute('tabindex', '-1');
          window.setTimeout(function () { target.focus({ preventScroll: true }); }, 0);
        }
      });
    });
    onMediaChange(window.matchMedia('(min-width: 1081px)'), function (query) { if (query.matches) closeDrawer(); });
  }

  // ---- App bar: tonal when scrolled, plus reading progress; back-to-top FAB. ----
  var appBar = document.querySelector('.app-bar');
  var progress = document.querySelector('.scroll-progress');
  var toTop = document.querySelector('.to-top');
  var navLinks = Array.prototype.slice.call(document.querySelectorAll('.nav-link[href^="#"], .drawer-link[href^="#"]'));
  var navSections = navLinks.map(function (link) {
    return { link: link, section: document.getElementById(link.getAttribute('href').slice(1)) };
  }).filter(function (item) { return item.section; });
  var framePending = false;
  function onFrame() {
    framePending = false;
    var y = window.scrollY;
    var max = document.documentElement.scrollHeight - window.innerHeight;
    if (appBar) appBar.classList.toggle('is-scrolled', y > 8);
    if (progress) progress.style.transform = 'scaleX(' + (max > 0 ? Math.min(1, y / max) : 0) + ')';
    if (toTop) toTop.classList.toggle('is-shown', y > window.innerHeight * 1.2);
    if (lightbox && lightbox.open) return;
    var marker = (appBar ? appBar.getBoundingClientRect().bottom : 0) + Math.min(window.innerHeight * 0.25, 200);
    navSections.forEach(function (item) {
      var bounds = item.section.getBoundingClientRect();
      if (bounds.top <= marker && bounds.bottom > marker) item.link.setAttribute('aria-current', 'location');
      else item.link.removeAttribute('aria-current');
    });
  }
  function schedule() {
    if (framePending) return;
    framePending = true;
    window.requestAnimationFrame(onFrame);
  }
  window.addEventListener('scroll', schedule, { passive: true });
  window.addEventListener('resize', schedule);
  window.addEventListener('load', schedule);
  if (toTop) toTop.addEventListener('click', function () {
    window.scrollTo({ top: 0, behavior: scrollBehavior() });
    var brand = document.querySelector('.app-bar .brand');
    if (brand) brand.focus({ preventScroll: true });
  });

  // ---- Reveal on scroll. Everything is visible without JavaScript or with reduced motion. ----
  var revealItems = document.querySelectorAll('.reveal');
  if (!reduceMotion && 'IntersectionObserver' in window) {
    var revealObserver = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (!entry.isIntersecting) return;
        entry.target.classList.add('is-visible');
        revealObserver.unobserve(entry.target);
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.06 });
    revealItems.forEach(function (item) { revealObserver.observe(item); });
  } else {
    revealItems.forEach(function (item) { item.classList.add('is-visible'); });
  }
  // A jump link must never land on a still-hidden section.
  window.addEventListener('hashchange', function () { revealItems.forEach(function (item) { item.classList.add('is-visible'); }); });
  // Opening the page on a #section link: lazy images above the target can still load and push it down,
  // so keep the target in place for a few seconds unless the reader starts scrolling on their own.
  if (window.location.hash.length > 1) {
    revealItems.forEach(function (item) { item.classList.add('is-visible'); });
    var hashTarget = document.getElementById(decodeURIComponent(window.location.hash.slice(1)));
    if (hashTarget) {
      var holdUntil = Date.now() + 6000;
      var released = false;
      var release = function () { released = true; };
      ['wheel', 'touchstart', 'keydown', 'pointerdown'].forEach(function (type) {
        window.addEventListener(type, release, { once: true, passive: true });
      });
      var settle = function () {
        if (released || Date.now() > holdUntil) return;
        hashTarget.scrollIntoView({ behavior: 'instant' });
      };
      document.addEventListener('load', function (event) { if (event.target.tagName === 'IMG') settle(); }, true);
      // Any reflow above the target (late images, fonts, a resized window) moves it, so follow the page's height too.
      if ('ResizeObserver' in window) {
        var heightWatch = new ResizeObserver(function () {
          if (released || Date.now() > holdUntil) { heightWatch.disconnect(); return; }
          settle();
        });
        heightWatch.observe(document.body);
      }
      window.addEventListener('resize', settle);
      requestAnimationFrame(settle);
      window.addEventListener('load', settle);
      if (document.fonts && document.fonts.ready) document.fonts.ready.then(settle);
    }
  }

  // ---- Tabs for the overlay wardrobe (all panels stay visible without JavaScript). ----
  document.querySelectorAll('[data-tabs]').forEach(function (container) {
    var list = container.querySelector('[role="tablist"]');
    if (!list) return;
    var tabs = Array.prototype.slice.call(list.querySelectorAll('[role="tab"]'));
    function select(tab, focus) {
      tabs.forEach(function (item) {
        var active = item === tab;
        item.setAttribute('aria-selected', String(active));
        item.tabIndex = active ? 0 : -1;
        var panel = document.getElementById(item.getAttribute('aria-controls'));
        if (panel) panel.hidden = !active;
      });
      if (focus) tab.focus();
    }
    tabs.forEach(function (tab, index) {
      tab.addEventListener('click', function () { select(tab, false); });
      tab.addEventListener('keydown', function (event) {
        var next = null;
        if (event.key === 'ArrowRight') next = tabs[(index + 1) % tabs.length];
        else if (event.key === 'ArrowLeft') next = tabs[(index - 1 + tabs.length) % tabs.length];
        else if (event.key === 'Home') next = tabs[0];
        else if (event.key === 'End') next = tabs[tabs.length - 1];
        if (next) { event.preventDefault(); select(next, true); }
      });
    });
    list.hidden = false;
    container.classList.add('tabs-ready');
    select(tabs.filter(function (tab) { return tab.getAttribute('aria-selected') === 'true'; })[0] || tabs[0], false);
  });

  // ---- Accessible screenshot preview. Source labels are kept separate from button labels. ----
  var lightbox = document.getElementById('image-lightbox');
  var lightboxImage = document.getElementById('lightbox-image');
  var lightboxCaption = document.getElementById('lightbox-caption');
  var lightboxClose = lightbox && lightbox.querySelector('.lightbox-close');
  var lightboxOpener = null;
  var bodyScrollState = null;
  var zoomSurfaces = [];

  function imageForSurface(surface) {
    return surface.querySelector('img.is-active') || surface.querySelector('img');
  }
  function labelForSurface(surface, image) {
    if (surface.hasAttribute('data-slideshow')) {
      var slides = Array.prototype.slice.call(surface.querySelectorAll('img'));
      return t(surface.getAttribute('data-preview-label') || 'Svartifoss preview') +
        ' · ' + (slides.indexOf(image) + 1) + '/' + slides.length;
    }
    return image.getAttribute('alt') || t(surface.getAttribute('data-preview-label') || 'Svartifoss preview');
  }
  function updateSurfaceLabel(surface) {
    var img = imageForSurface(surface);
    if (!img) return;
    surface.setAttribute('aria-label', t('Open enlarged image') + ': ' + labelForSurface(surface, img));
  }
  function lockBodyScroll() {
    if (bodyScrollState) return;
    var body = document.body;
    bodyScrollState = {
      x: window.scrollX, y: window.scrollY,
      position: body.style.position, top: body.style.top, left: body.style.left,
      width: body.style.width, overflow: body.style.overflow,
      paddingRight: body.style.paddingRight
    };
    var scrollbar = window.innerWidth - document.documentElement.clientWidth;
    var padding = parseFloat(window.getComputedStyle(body).paddingRight) || 0;
    body.style.position = 'fixed';
    body.style.top = -bodyScrollState.y + 'px';
    body.style.left = -bodyScrollState.x + 'px';
    body.style.width = '100%';
    body.style.overflow = 'hidden';
    if (scrollbar > 0) body.style.paddingRight = (padding + scrollbar) + 'px';
  }
  function restoreBodyScroll() {
    if (!bodyScrollState) return;
    var previous = bodyScrollState;
    bodyScrollState = null;
    ['position', 'top', 'left', 'width', 'overflow', 'paddingRight'].forEach(function (key) {
      document.body.style[key] = previous[key];
    });
    window.scrollTo({ left: previous.x, top: previous.y, behavior: 'instant' });
  }
  function openLightbox(surface) {
    if (!lightbox || !lightboxImage || lightbox.open) return;
    var img = imageForSurface(surface);
    if (!img) return;
    closeDrawer();
    lightboxOpener = surface;
    var label = labelForSurface(surface, img);
    lightboxImage.src = img.currentSrc || img.src;
    lightboxImage.alt = label;
    lightboxImage.setAttribute('data-i18n-dynamic', '');
    if (lightboxCaption) {
      lightboxCaption.setAttribute('data-i18n-dynamic', '');
      lightboxCaption.textContent = label;
    }
    lockBodyScroll();
    if (typeof lightbox.showModal === 'function') lightbox.showModal();
    else lightbox.setAttribute('open', '');
    if (lightboxClose) lightboxClose.focus({ preventScroll: true });
  }
  function finishLightboxClose() {
    restoreBodyScroll();
    if (lightboxImage) lightboxImage.removeAttribute('src');
    if (lightboxOpener && lightboxOpener.isConnected) lightboxOpener.focus({ preventScroll: true });
    lightboxOpener = null;
  }
  function closeLightbox() {
    if (!lightbox || !lightbox.open) return;
    if (typeof lightbox.close === 'function') lightbox.close();
    else {
      lightbox.removeAttribute('open');
      finishLightboxClose();
    }
  }
  document.querySelectorAll('.hero-art, .slideshow, .face-tile, .mural-cell, .film-card, .control-shot, .content-shot, .compare-track, .detail-card-thumb, .theme-card-preview').forEach(function (surface) {
    if (surface.closest('[aria-hidden="true"]') || !imageForSurface(surface)) return;
    surface.setAttribute('data-preview-label', surface.getAttribute('aria-label') || 'Svartifoss preview');
    surface.classList.add('zoom-surface');
    surface.setAttribute('tabindex', '0');
    surface.setAttribute('role', 'button');
    updateSurfaceLabel(surface);
    zoomSurfaces.push(surface);
    surface.addEventListener('click', function () { openLightbox(surface); });
    surface.addEventListener('keydown', function (event) {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        openLightbox(surface);
      }
    });
  });
  if (lightbox) {
    lightbox.addEventListener('click', function (event) {
      if (event.target === lightbox) closeLightbox();
    });
    lightbox.addEventListener('close', finishLightboxClose);
    lightbox.addEventListener('keydown', function (event) {
      if (event.key === 'Escape' && typeof lightbox.close !== 'function') closeLightbox();
    });
  }
  if (lightboxClose) lightboxClose.addEventListener('click', closeLightbox);

  // ---- Slides pause while being inspected, in background tabs, and for reduced motion. ----
  var slideshows = [];
  function initSlideshow(el, intervalMs) {
    if (!el) return;
    var slides = el.querySelectorAll('img');
    var frame = el.closest('.sync-frame');
    if (slides.length < 2 || !frame) return;
    var index = Math.max(0, Array.prototype.findIndex.call(slides, function (img) {
      return img.classList.contains('is-active');
    }));
    var timer = null;
    var userPaused = false;
    var motionOverride = false;
    var hovered = false;
    var focused = el.contains(document.activeElement);
    var toggle = document.createElement('button');
    toggle.type = 'button';
    toggle.className = 'slideshow-toggle';
    toggle.setAttribute('data-i18n-dynamic', '');
    frame.appendChild(toggle);

    function isPaused() { return userPaused || (reduceMotion && !motionOverride); }
    function updateToggle() {
      toggle.textContent = t(isPaused() ? 'Play slideshow' : 'Pause slideshow');
      toggle.setAttribute('aria-pressed', String(isPaused()));
    }
    function scheduleSlide() {
      window.clearTimeout(timer);
      timer = null;
      if (isPaused() || hovered || focused || document.hidden || (lightbox && lightbox.open)) return;
      timer = window.setTimeout(function () {
        var next = (index + 1) % slides.length;
        // Keep the current frame until the next image is ready.
        if (slides[next].complete && slides[next].naturalWidth > 0) {
          slides[index].classList.remove('is-active');
          index = next;
          slides[index].classList.add('is-active');
          updateSurfaceLabel(el);
        } else if (slides[next].loading === 'lazy') {
          slides[next].loading = 'eager';
        }
        scheduleSlide();
      }, intervalMs);
    }
    toggle.addEventListener('click', function () {
      var playing = isPaused();
      userPaused = !playing;
      motionOverride = playing;
      updateToggle();
      scheduleSlide();
    });
    el.addEventListener('pointerenter', function (event) {
      if (event.pointerType === 'touch') return;
      hovered = true;
      scheduleSlide();
    });
    el.addEventListener('pointerleave', function () { hovered = false; scheduleSlide(); });
    el.addEventListener('focusin', function () { focused = true; scheduleSlide(); });
    el.addEventListener('focusout', function (event) {
      focused = el.contains(event.relatedTarget);
      scheduleSlide();
    });
    document.addEventListener('visibilitychange', scheduleSlide);
    if (lightbox) lightbox.addEventListener('close', scheduleSlide);
    slideshows.push({
      updateLabel: updateToggle,
      motionChanged: function () { motionOverride = false; updateToggle(); scheduleSlide(); }
    });
    updateToggle();
    scheduleSlide();
  }
  initSlideshow(document.querySelector('[data-slideshow="watch"]'), 4000);
  initSlideshow(document.querySelector('[data-slideshow="phone"]'), 4800);
  onMediaChange(motionQuery, function () {
    reduceMotion = motionQuery.matches;
    slideshows.forEach(function (slideshow) { slideshow.motionChanged(); });
  });

  // ---- Commit the comparison only after all four images load; stale requests never win. ----
  var FACE_DISPLAY_NAMES = {
    classic: 'Classic', expressive: 'Expressive', poster: 'Poster', studio: 'Studio',
    material: 'Material', immersive: 'Immersive', carousel: 'Carousel', chat: 'Chat',
    split: 'Split', note: 'Note', verse: 'Verse', metadata: 'Metadata', artist: 'Artist',
    ribbon: 'Ribbon', frame: 'Frame'
  };
  var compareButtons = document.querySelectorAll('.compare-face-swatch');
  var compareTracks = document.querySelectorAll('.compare-track');
  var compareContainer = document.querySelector('.compare-tracks');
  var compareStatus = document.getElementById('compare-status');
  var compareRequest = 0;
  var compareFace = 'classic';
  var compareMessage = '';
  function updateCompareStatus(message) {
    compareMessage = message;
    if (!compareStatus) return;
    compareStatus.setAttribute('data-i18n-dynamic', '');
    compareStatus.textContent = message ? t(message) + (message === 'Preview updated' ? ': ' + FACE_DISPLAY_NAMES[compareFace] : '') : '';
  }
  function updateCompareLabels() {
    compareTracks.forEach(function (track) {
      var img = track.querySelector('img');
      var caption = track.querySelector('figcaption');
      var title = caption && caption.querySelector('strong');
      var artist = caption && caption.querySelector('span:not(.dot)');
      if (!img) return;
      img.setAttribute('data-i18n-dynamic', '');
      img.alt = FACE_DISPLAY_NAMES[compareFace] + ' · ' +
        (title ? title.textContent : '') + (artist ? ' · ' + artist.textContent.trim() : '');
      updateSurfaceLabel(track);
    });
  }
  function preloadImage(src) {
    return new Promise(function (resolve, reject) {
      var img = new Image();
      img.onload = function () {
        if (typeof img.decode === 'function') img.decode().then(function () { resolve(img); }, reject);
        else resolve(img);
      };
      img.onerror = reject;
      img.src = src;
    });
  }
  if (compareButtons.length && compareTracks.length) {
    var initialFace = document.querySelector('.compare-face-swatch.is-active');
    if (initialFace) compareFace = initialFace.getAttribute('data-face');
    updateCompareLabels();
    compareButtons.forEach(function (button) {
      button.addEventListener('click', function () {
        var face = button.getAttribute('data-face');
        if (!Object.prototype.hasOwnProperty.call(FACE_DISPLAY_NAMES, face)) return;
        var request = ++compareRequest;
        compareButtons.forEach(function (item) { item.classList.remove('is-loading'); });
        if (face === compareFace) {
          if (compareContainer) compareContainer.removeAttribute('aria-busy');
          updateCompareStatus('');
          return;
        }
        button.classList.add('is-loading');
        if (compareContainer) compareContainer.setAttribute('aria-busy', 'true');
        updateCompareStatus('Loading preview');
        var images = Array.prototype.map.call(compareTracks, function (track) {
          return preloadImage('../images/compare-' + face + '-' + track.getAttribute('data-track') + '.png');
        });
        Promise.all(images).then(function (loaded) {
          if (request !== compareRequest) return;
          compareFace = face;
          compareTracks.forEach(function (track, index) { track.querySelector('img').src = loaded[index].src; });
          compareButtons.forEach(function (item) {
            var active = item === button;
            item.classList.toggle('is-active', active);
            item.classList.remove('is-loading');
            item.setAttribute('aria-pressed', String(active));
          });
          if (compareContainer) compareContainer.removeAttribute('aria-busy');
          updateCompareLabels();
          updateCompareStatus('Preview updated');
        }).catch(function () {
          if (request !== compareRequest) return;
          button.classList.remove('is-loading');
          if (compareContainer) compareContainer.removeAttribute('aria-busy');
          updateCompareStatus('Preview unavailable');
        });
      });
    });
  }

  // ---- Horizontal strips keep native wheel/touch scrolling and support deliberate mouse drags. ----
  function enableMouseDrag(strip) {
    var pointer = null;
    var startX = 0;
    var startScroll = 0;
    var dragging = false;
    var suppressClick = false;
    var resetClickTimer = null;
    strip.addEventListener('pointerdown', function (event) {
      if (event.pointerType !== 'mouse' || event.button !== 0) return;
      window.clearTimeout(resetClickTimer);
      pointer = event.pointerId;
      startX = event.clientX;
      startScroll = strip.scrollLeft;
      dragging = false;
      suppressClick = false;
    });
    strip.addEventListener('pointermove', function (event) {
      if (event.pointerId !== pointer) return;
      if (!event.buttons) { endDrag(); return; }
      var delta = event.clientX - startX;
      if (!dragging && Math.abs(delta) < 7) return;
      if (!dragging) {
        dragging = true;
        strip.classList.add('dragging');
        strip.setPointerCapture(pointer);
      }
      event.preventDefault();
      strip.scrollLeft = startScroll - delta;
    });
    function endDrag() {
      if (pointer === null) return;
      suppressClick = dragging;
      var endedPointer = pointer;
      pointer = null;
      dragging = false;
      strip.classList.remove('dragging');
      if (strip.hasPointerCapture(endedPointer)) strip.releasePointerCapture(endedPointer);
      resetClickTimer = window.setTimeout(function () { suppressClick = false; }, 0);
    }
    strip.addEventListener('pointerup', endDrag);
    strip.addEventListener('pointercancel', endDrag);
    strip.addEventListener('lostpointercapture', endDrag);
    strip.addEventListener('pointerleave', function () { if (!dragging) endDrag(); });
    strip.addEventListener('dragstart', function (event) { event.preventDefault(); });
    strip.addEventListener('click', function (event) {
      if (!suppressClick) return;
      event.preventDefault();
      event.stopImmediatePropagation();
      suppressClick = false;
    }, true);
  }
  document.querySelectorAll('.filmstrip').forEach(function (strip) {
    enableMouseDrag(strip);
    var controls = document.querySelector('[data-strip="' + strip.id + '"]');
    if (!controls) return;
    var previous = controls.querySelector('.film-nav.prev');
    var next = controls.querySelector('.film-nav.next');
    if (!previous || !next) return;
    function step() {
      var card = strip.querySelector('.film-card, .face-tile');
      var gap = parseFloat(window.getComputedStyle(strip).columnGap) || 18;
      var perView = card ? Math.max(1, Math.floor(strip.clientWidth / (card.offsetWidth + gap)) - 1) : 2;
      return card ? (card.offsetWidth + gap) * perView : 300;
    }
    function updateNavState() {
      previous.disabled = strip.scrollLeft <= 1;
      next.disabled = strip.scrollLeft >= strip.scrollWidth - strip.clientWidth - 1;
    }
    previous.addEventListener('click', function () { strip.scrollBy({ left: -step(), behavior: scrollBehavior() }); });
    next.addEventListener('click', function () { strip.scrollBy({ left: step(), behavior: scrollBehavior() }); });
    strip.addEventListener('scroll', updateNavState, { passive: true });
    window.addEventListener('resize', updateNavState);
    window.addEventListener('load', updateNavState);
    if (document.fonts && document.fonts.ready) document.fonts.ready.then(updateNavState);
    updateNavState();
  });

  // ---- Release facts from GitHub (same sources and rules as the published page). ----
  function setText(key, value) {
    document.querySelectorAll('[data-stat="' + key + '"]').forEach(function (el) {
      el.setAttribute('data-i18n-dynamic', '');
      el.textContent = value;
    });
  }
  var releaseVersion = '';
  var latestReleaseUrl = 'https://github.com/gabrielluizone/Svartifoss/releases/latest';
  document.querySelectorAll('[data-dl]').forEach(function (link) { link.href = latestReleaseUrl; });
  setText('version', t('See releases'));

  // GitHub's latest endpoint excludes prereleases; exact asset names match the app updater.
  fetch('https://api.github.com/repos/gabrielluizone/Svartifoss/releases/latest')
    .then(function (response) {
      if (!response.ok) throw new Error('Release unavailable');
      return response.json();
    })
    .then(function (release) {
      if (!release || release.draft || release.prerelease || !release.tag_name) return;
      releaseVersion = release.tag_name;
      setText('version', releaseVersion);
      ['mobile', 'wear'].forEach(function (module) {
        var asset = (release.assets || []).find(function (item) {
          return item.name === module + '-release.apk' &&
            typeof item.browser_download_url === 'string' &&
            item.browser_download_url.indexOf('https://github.com/gabrielluizone/Svartifoss/releases/download/') === 0;
        });
        if (asset) document.querySelectorAll('[data-dl="' + module + '"]').forEach(function (link) {
          link.href = asset.browser_download_url;
        });
      });
    })
    .catch(function () { setText('version', t('See releases')); });

  // Phone APK downloads across every GitHub release (about one per installation), as on the published page.
  var githubDownloads = null;
  function renderDownloads() {
    setText('downloads', githubDownloads === null ? '–' : githubDownloads.toLocaleString(document.documentElement.lang || 'en'));
  }
  fetch('https://api.github.com/repos/gabrielluizone/Svartifoss/releases?per_page=100')
    .then(function (response) {
      if (!response.ok) throw new Error('Releases unavailable');
      return response.json();
    })
    .then(function (releases) {
      if (!Array.isArray(releases)) return;
      var total = 0;
      var counted = false;
      releases.forEach(function (release) {
        if (!release || release.draft) return;
        (release.assets || []).forEach(function (asset) {
          if (!/mobile.*\.apk$/i.test(asset.name) || !Number.isFinite(asset.download_count)) return;
          total += asset.download_count;
          counted = true;
        });
      });
      if (!counted) return;
      githubDownloads = total;
      renderDownloads();
    })
    .catch(function () {});

  document.addEventListener('svartifoss:languagechange', function () {
    if (drawerLanguage && languageSelect) drawerLanguage.value = languageSelect.value;
    updateCompareLabels();
    updateCompareStatus(compareMessage);
    zoomSurfaces.forEach(updateSurfaceLabel);
    slideshows.forEach(function (slideshow) { slideshow.updateLabel(); });
    setText('version', releaseVersion || t('See releases'));
    renderDownloads();
  });

  schedule();
})();
