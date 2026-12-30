/* Svartifoss site motion layer: reveals, ripples, nav progress and hero orbits.
   It only adds classes and decorative elements, so the page works the same without it. */
(function () {
  'use strict';

  var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var root = document.documentElement;
  root.classList.add('mo-js');

  // ---- Opening the page on a #section link ----
  // Images above the target keep loading after the jump and push it down,
  // so keep the target in place for a few seconds unless the reader scrolls on their own.
  function holdHashTarget() {
    if (window.location.hash.length < 2) return;
    var target = document.getElementById(decodeURIComponent(window.location.hash.slice(1)));
    if (!target) return;
    var until = Date.now() + 6000;
    var released = false;
    ['wheel', 'touchstart', 'keydown', 'pointerdown'].forEach(function (type) {
      window.addEventListener(type, function () { released = true; }, { once: true, passive: true });
    });
    function settle() {
      if (released || Date.now() > until) return;
      target.scrollIntoView({ behavior: 'instant' });
    }
    if ('ResizeObserver' in window) {
      var watch = new ResizeObserver(function () {
        if (released || Date.now() > until) { watch.disconnect(); return; }
        settle();
      });
      watch.observe(document.body);
    }
    document.addEventListener('load', function (event) { if (event.target.tagName === 'IMG') settle(); }, true);
    window.addEventListener('load', settle);
    requestAnimationFrame(settle);
  }

  // ---- Nav: reading progress and a shadow once the page has scrolled ----
  var nav = document.querySelector('.nav');
  var bar = null;
  if (nav) {
    bar = document.createElement('div');
    bar.className = 'mo-progress';
    bar.setAttribute('aria-hidden', 'true');
    nav.appendChild(bar);
  }
  var ticking = false;
  function onScroll() {
    if (ticking) return;
    ticking = true;
    requestAnimationFrame(function () {
      ticking = false;
      var max = document.documentElement.scrollHeight - window.innerHeight;
      var y = window.scrollY || window.pageYOffset;
      if (bar) bar.style.transform = 'scaleX(' + (max > 0 ? Math.min(1, y / max) : 0) + ')';
      if (nav) nav.classList.toggle('mo-scrolled', y > 8);
    });
  }
  window.addEventListener('scroll', onScroll, { passive: true });
  window.addEventListener('resize', onScroll);
  onScroll();

  // ---- Hero: two orbiting rings behind the watch ----
  var heroArt = document.querySelector('.hero-art');
  if (heroArt) {
    ['mo-orbit', 'mo-orbit two'].forEach(function (name) {
      var ring = document.createElement('div');
      ring.className = name;
      ring.setAttribute('aria-hidden', 'true');
      heroArt.insertBefore(ring, heroArt.firstChild);
    });
  }

  // ---- Ripple on pressable things ----
  var rippleSelector = '.btn, .nav-download, .nav-toggle, .compare-face-swatch, .sim-chip, .sim-hint, .sim-track, .lightbox-close, .filmstrip-btn, button[role="tab"]';
  document.addEventListener('pointerdown', function (event) {
    if (reduce || event.button !== 0) return;
    var host = event.target.closest(rippleSelector);
    if (!host) return;
    host.classList.add('mo-ripple-host');
    var rect = host.getBoundingClientRect();
    var size = Math.max(rect.width, rect.height) * 2.2;
    var dot = document.createElement('span');
    dot.className = 'mo-ripple';
    dot.style.width = dot.style.height = size + 'px';
    dot.style.left = (event.clientX - rect.left - size / 2) + 'px';
    dot.style.top = (event.clientY - rect.top - size / 2) + 'px';
    host.appendChild(dot);
    dot.addEventListener('animationend', function () { dot.remove(); });
  });

  // ---- Scroll reveal: section blocks, with a short stagger inside grids and lists ----
  var groupSelector = '.feature-grid, .compare-tracks, .community-steps, .compat-grid, .content-real-grid, .control-story-list, .detail-grid, .steps, .content-fact-list';
  var items = [];
  document.querySelectorAll('main section > .wrap > *').forEach(function (block) {
    if (block.matches(groupSelector)) {
      Array.prototype.forEach.call(block.children, function (child, index) {
        child.style.setProperty('--mo-delay', Math.min(index, 8) * 0.06 + 's');
        items.push(child);
      });
    } else {
      items.push(block);
    }
  });
  var rows = Array.prototype.slice.call(document.querySelectorAll('.mural-row'));
  rows.forEach(function (row) {
    Array.prototype.forEach.call(row.children, function (child, index) { child.style.setProperty('--mo-i', Math.min(index, 10)); });
  });

  function showAll() {
    items.forEach(function (item) { item.classList.add('mo-in'); });
    rows.forEach(function (row) { row.classList.add('mo-in'); });
  }

  holdHashTarget();

  if (reduce || !('IntersectionObserver' in window)) {
    items.forEach(function (item) { item.classList.add('mo-reveal', 'mo-in'); });
    return;
  }

  items.forEach(function (item) {
    // Anything already on screen at load shows at once, so nothing blinks.
    var box = item.getBoundingClientRect();
    item.classList.add('mo-reveal');
    if (box.top < window.innerHeight && box.bottom > 0) item.classList.add('mo-in');
  });
  var observer = new IntersectionObserver(function (entries) {
    entries.forEach(function (entry) {
      if (!entry.isIntersecting) return;
      entry.target.classList.add('mo-in');
      observer.unobserve(entry.target);
    });
  }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });
  items.forEach(function (item) { if (!item.classList.contains('mo-in')) observer.observe(item); });
  rows.forEach(function (row) { observer.observe(row); });

  // A #link must never land on a section that is still hidden.
  if (window.location.hash.length > 1) showAll();
  window.addEventListener('hashchange', showAll);
  window.addEventListener('beforeprint', showAll);
})();
