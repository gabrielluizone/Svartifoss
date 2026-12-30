/* Svartifoss live demo: a simulated watch player.
   It reuses the real Immersive captures as cover art and recreates three faces in HTML,
   so visitors can try the gestures without installing anything. */
(function () {
  'use strict';

  var screen = document.getElementById('sim-screen');
  if (!screen) return;

  function t(key) { return window.SvartifossI18n ? window.SvartifossI18n.t(key) : key; }
  var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Durations and accents come from the real captures of these four tracks.
  var TRACKS = [
    { id: 'escapism', title: 'escapism', artist: 'far.north', duration: 101, start: 37, accent: '#a3b3e0', root: 220.0, minor: true, tempo: 70 },
    { id: 'breaks', title: 'Before It Breaks', artist: 'Brandi Carlile', duration: 236, start: 48, accent: '#ddb06e', root: 196.0, minor: false, tempo: 78 },
    { id: 'sirens', title: 'Talking to Sirens', artist: 'Thirteen Senses', duration: 241, start: 58, accent: '#eaa45c', root: 246.94, minor: false, tempo: 86 },
    { id: 'comatose', title: 'Comatose', artist: 'Skillet', duration: 230, start: 81, accent: '#a0cda7', root: 164.81, minor: true, tempo: 92 }
  ];
  function artUrl(track) { return '../images/compare-immersive-' + track.id + '.png'; }
  TRACKS.forEach(function (track) { var img = new Image(); img.src = artUrl(track); });

  var el = {
    art: screen.querySelector('.sim-art:not(.next)'),
    artNext: screen.querySelector('.sim-art.next'),
    clock: screen.querySelector('.sim-clock'),
    meta: screen.querySelector('.sim-meta'),
    artist: screen.querySelector('.sim-artist'),
    title: screen.querySelector('.sim-title'),
    time: screen.querySelector('.sim-time'),
    flash: screen.querySelector('.sim-flash'),
    volume: screen.querySelector('.sim-volume-label strong'),
    upnext: screen.querySelector('.sim-upnext strong'),
    toast: screen.querySelector('.sim-toast'),
    status: document.getElementById('sim-status'),
    sound: document.querySelector('.sim-sound'),
    soundLabel: document.querySelector('.sim-sound .on'),
    crown: document.querySelector('.sim-crown')
  };

  var state = {
    index: 0,
    elapsed: TRACKS[0].start,
    playing: false,
    volume: 0.6,
    shuffle: false,
    repeat: false,
    liked: {},
    panel: false,
    started: false,
    visible: false
  };

  // ---- Rendering ----
  function fmt(seconds) {
    seconds = Math.max(0, Math.floor(seconds));
    return Math.floor(seconds / 60) + ':' + ('0' + (seconds % 60)).slice(-2);
  }
  var lastSecond = -1;
  function renderProgress(force) {
    var track = TRACKS[state.index];
    var p = Math.min(1, state.elapsed / track.duration);
    screen.style.setProperty('--p', p.toFixed(4));
    var second = Math.floor(state.elapsed);
    if (force || second !== lastSecond) {
      lastSecond = second;
      el.time.textContent = fmt(state.elapsed) + ' / ' + fmt(track.duration);
    }
  }
  function renderClock() {
    var now = new Date();
    el.clock.textContent = now.getHours() + ':' + ('0' + now.getMinutes()).slice(-2);
  }
  function nextIndex(step) {
    if (state.shuffle && step > 0) {
      var pick = state.index;
      while (pick === state.index) pick = Math.floor(Math.random() * TRACKS.length);
      return pick;
    }
    return (state.index + step + TRACKS.length) % TRACKS.length;
  }
  function renderTrack(direction) {
    var track = TRACKS[state.index];
    screen.style.setProperty('--acc', track.accent);
    el.artist.textContent = track.artist;
    el.title.textContent = track.title;
    el.upnext.textContent = state.shuffle ? t('Shuffle') : TRACKS[nextIndex(1)].title;
    var like = screen.querySelector('[data-sim="like"]');
    like.classList.toggle('is-on', !!state.liked[track.id]);
    like.setAttribute('aria-pressed', String(!!state.liked[track.id]));
    document.querySelectorAll('.sim-track').forEach(function (button) {
      var active = Number(button.getAttribute('data-track')) === state.index;
      button.classList.toggle('is-active', active);
      if (active) button.setAttribute('aria-current', 'true'); else button.removeAttribute('aria-current');
    });
    var url = 'url("' + artUrl(track) + '")';
    if (!direction || reduce) {
      el.art.style.backgroundImage = url;
    } else {
      el.artNext.style.backgroundImage = url;
      el.artNext.classList.add('is-in');
      window.setTimeout(function () {
        el.art.style.backgroundImage = url;
        el.artNext.classList.remove('is-in');
      }, 600);
      el.meta.classList.remove('slide-next', 'slide-prev');
      void el.meta.offsetWidth;
      el.meta.classList.add(direction > 0 ? 'slide-next' : 'slide-prev');
    }
    renderProgress(true);
  }
  function renderVolume() {
    screen.style.setProperty('--v', state.volume.toFixed(2));
    el.volume.textContent = Math.round(state.volume * 100) + '%';
  }
  function announce(message) { if (el.status) el.status.textContent = message; }

  var toastTimer = 0;
  function toast(message) {
    el.toast.textContent = message;
    el.toast.classList.add('is-on');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(function () { el.toast.classList.remove('is-on'); }, 1300);
  }

  // ---- Actions ----
  function setPlaying(playing, silent) {
    state.playing = playing;
    screen.classList.toggle('is-playing', playing);
    audio.sync();
    if (!silent) announce(t(playing ? 'Playing' : 'Paused'));
  }
  function flash() {
    el.flash.classList.remove('is-on', 'show-play', 'show-pause');
    void el.flash.offsetWidth;
    el.flash.classList.add(state.playing ? 'show-play' : 'show-pause', 'is-on');
  }
  function toggle(source) {
    setPlaying(!state.playing);
    flash();
    if (source) toast(source + ' · ' + t(state.playing ? 'Play' : 'Pause'));
  }
  function go(step, source) {
    state.index = nextIndex(step);
    state.elapsed = 0;
    renderTrack(step);
    audio.retune();
    var track = TRACKS[state.index];
    announce(t('Now playing') + ': ' + track.title + ', ' + track.artist);
    if (source) toast(source + ' · ' + t(step > 0 ? 'Next track' : 'Previous track'));
  }
  function pick(index) {
    if (index === state.index) { if (!state.playing) setPlaying(true); return; }
    var step = index > state.index ? 1 : -1;
    state.index = index;
    state.elapsed = 0;
    renderTrack(step);
    audio.retune();
    if (!state.playing) setPlaying(true, true);
    var track = TRACKS[state.index];
    announce(t('Now playing') + ': ' + track.title + ', ' + track.artist);
  }
  var volumeTimer = 0;
  function changeVolume(delta, source) {
    state.volume = Math.max(0, Math.min(1, Math.round((state.volume + delta) * 100) / 100));
    renderVolume();
    audio.level();
    screen.classList.add('show-volume');
    window.clearTimeout(volumeTimer);
    volumeTimer = window.setTimeout(function () { screen.classList.remove('show-volume'); }, 1100);
    if (source) toast(source + ' · ' + t('Volume'));
  }
  function setPanel(open, source) {
    state.panel = open;
    screen.classList.toggle('show-panel', open);
    var panel = screen.querySelector('.sim-panel');
    panel.setAttribute('aria-hidden', String(!open));
    panel.querySelectorAll('button').forEach(function (button) { button.tabIndex = open ? 0 : -1; });
    if (open && source) toast(source + ' · ' + t('Quick panel'));
  }
  function seekTo(fraction) {
    var track = TRACKS[state.index];
    state.elapsed = Math.max(0, Math.min(track.duration - 1, fraction * track.duration));
    renderProgress(true);
  }

  // ---- Gestures on the screen ----
  var gesture = null;
  var tapTimer = 0;
  var lastTap = 0;
  function geometry(event) {
    var rect = screen.getBoundingClientRect();
    var cx = rect.left + rect.width / 2;
    var cy = rect.top + rect.height / 2;
    var dx = event.clientX - cx;
    var dy = event.clientY - cy;
    return { r: rect.width / 2, dist: Math.sqrt(dx * dx + dy * dy), angle: (Math.atan2(dx, -dy) / (Math.PI * 2) + 1) % 1 };
  }
  screen.addEventListener('pointerdown', function (event) {
    if (event.button !== 0 || event.target.closest('button')) return;
    var g = geometry(event);
    gesture = { x: event.clientX, y: event.clientY, time: Date.now(), edge: !state.panel && g.dist > g.r * 0.78, moved: false };
    screen.setPointerCapture(event.pointerId);
    if (gesture.edge) {
      screen.classList.add('is-seeking');
      seekTo(g.angle);
    }
  });
  screen.addEventListener('pointermove', function (event) {
    if (!gesture) return;
    if (Math.abs(event.clientX - gesture.x) > 8 || Math.abs(event.clientY - gesture.y) > 8) gesture.moved = true;
    if (gesture.edge) seekTo(geometry(event).angle);
  });
  function endGesture(event) {
    if (!gesture) return;
    var current = gesture;
    gesture = null;
    if (current.edge) {
      screen.classList.remove('is-seeking');
      audio.retune();
      toast(t('Edge drag') + ' · ' + t('Seek'));
      return;
    }
    if (event.type === 'pointercancel') return;
    var dx = event.clientX - current.x;
    var dy = event.clientY - current.y;
    if (Math.abs(dx) > 40 && Math.abs(dx) > Math.abs(dy)) {
      if (state.panel) { setPanel(false); return; }
      go(dx < 0 ? 1 : -1, t(dx < 0 ? 'Swipe left' : 'Swipe right'));
      return;
    }
    if (current.moved) return;
    var now = Date.now();
    if (now - lastTap < 300) {
      window.clearTimeout(tapTimer);
      lastTap = 0;
      setPanel(!state.panel, t('Double-tap'));
      return;
    }
    lastTap = now;
    tapTimer = window.setTimeout(function () {
      if (state.panel) setPanel(false);
      else toggle(t('Tap'));
    }, 260);
  }
  screen.addEventListener('pointerup', endGesture);
  screen.addEventListener('pointercancel', endGesture);

  var wheelBudget = 0;
  function onWheel(event) {
    event.preventDefault();
    wheelBudget += event.deltaY;
    if (Math.abs(wheelBudget) < 40) return;
    changeVolume(wheelBudget < 0 ? 0.05 : -0.05, t('Crown'));
    wheelBudget = 0;
  }
  screen.addEventListener('wheel', onWheel, { passive: false });

  screen.addEventListener('keydown', function (event) {
    var key = event.key;
    if (key === ' ' || key === 'Enter') { if (event.target !== screen) return; event.preventDefault(); toggle(t('Tap')); }
    else if (key === 'ArrowRight') { event.preventDefault(); go(1, t('Swipe left')); }
    else if (key === 'ArrowLeft') { event.preventDefault(); go(-1, t('Swipe right')); }
    else if (key === 'ArrowUp') { event.preventDefault(); changeVolume(0.05, t('Crown')); }
    else if (key === 'ArrowDown') { event.preventDefault(); changeVolume(-0.05, t('Crown')); }
    else if (key === 'q' || key === 'Q') { setPanel(!state.panel, t('Double-tap')); }
    else if (key === 'Escape' && state.panel) { setPanel(false); }
  });

  // ---- Crown: press for play/pause, scroll or drag for volume ----
  if (el.crown) {
    var crownDrag = null;
    el.crown.addEventListener('wheel', onWheel, { passive: false });
    el.crown.addEventListener('pointerdown', function (event) {
      crownDrag = { y: event.clientY, used: false };
      el.crown.setPointerCapture(event.pointerId);
    });
    el.crown.addEventListener('pointermove', function (event) {
      if (!crownDrag) return;
      var dy = event.clientY - crownDrag.y;
      if (Math.abs(dy) >= 14) {
        changeVolume(dy < 0 ? 0.05 : -0.05, t('Crown'));
        crownDrag.y = event.clientY;
        crownDrag.used = true;
      }
    });
    el.crown.addEventListener('pointerup', function () {
      var drag = crownDrag;
      crownDrag = null;
      if (drag && !drag.used) toggle(t('Crown press'));
    });
    el.crown.addEventListener('keydown', function (event) {
      if (event.key === 'ArrowUp') { event.preventDefault(); changeVolume(0.05, t('Crown')); }
      if (event.key === 'ArrowDown') { event.preventDefault(); changeVolume(-0.05, t('Crown')); }
      if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); toggle(t('Crown press')); }
    });
  }

  // ---- Buttons on the watch and beside it ----
  document.querySelector('#simulator').addEventListener('click', function (event) {
    var button = event.target.closest('button[data-sim], .sim-chip[data-face], .sim-track[data-track]');
    if (!button || button === el.crown) return;
    if (button.classList.contains('sim-chip')) {
      var face = button.getAttribute('data-face');
      screen.setAttribute('data-face', face);
      document.querySelectorAll('.sim-chip').forEach(function (chip) {
        var on = chip === button;
        chip.classList.toggle('is-active', on);
        chip.setAttribute('aria-pressed', String(on));
      });
      announce(button.textContent.trim());
      return;
    }
    if (button.classList.contains('sim-track')) { pick(Number(button.getAttribute('data-track'))); return; }
    var action = button.getAttribute('data-sim');
    var onWatch = screen.contains(button);
    switch (action) {
      case 'toggle': toggle(onWatch ? null : t('Tap')); break;
      case 'next': if (onWatch && state.panel) setPanel(false); go(1, onWatch ? null : t('Swipe left')); break;
      case 'prev': go(-1, onWatch ? null : t('Swipe right')); break;
      case 'volup': changeVolume(0.1, t('Crown')); break;
      case 'panel': setPanel(!state.panel, t('Double-tap')); break;
      case 'seek':
        screen.classList.add('is-seeking');
        seekTo(Math.min(0.95, state.elapsed / TRACKS[state.index].duration + 0.15));
        window.setTimeout(function () { screen.classList.remove('is-seeking'); }, 700);
        toast(t('Edge drag') + ' · ' + t('Seek'));
        break;
      case 'shuffle':
        state.shuffle = !state.shuffle;
        button.classList.toggle('is-on', state.shuffle);
        button.setAttribute('aria-pressed', String(state.shuffle));
        renderTrack(0);
        toast(t(state.shuffle ? 'Shuffle on' : 'Shuffle off'));
        break;
      case 'repeat':
        state.repeat = !state.repeat;
        button.classList.toggle('is-on', state.repeat);
        button.setAttribute('aria-pressed', String(state.repeat));
        toast(t(state.repeat ? 'Repeat one on' : 'Repeat off'));
        break;
      case 'like':
        var id = TRACKS[state.index].id;
        state.liked[id] = !state.liked[id];
        renderTrack(0);
        toast(t(state.liked[id] ? 'Liked' : 'Like removed'));
        break;
      case 'sound': audio.toggle(); break;
    }
    if (!onWatch && action !== 'sound') screen.focus({ preventScroll: true });
  });

  // ---- A small generated tune, off until the visitor asks for it ----
  var audio = (function () {
    var ctx = null;
    var master = null;
    var enabled = false;
    var timer = 0;
    var nextTime = 0;
    var step = 0;
    var MAJOR = [[0, 4, 7], [-3, 0, 4], [-7, -3, 0], [-5, -1, 2]];
    var MINOR = [[0, 3, 7], [-4, 0, 3], [3, 7, 10], [-2, 2, 5]];
    function freq(root, semis) { return root * Math.pow(2, semis / 12); }
    function note(frequency, when, length, gain, type) {
      var osc = ctx.createOscillator();
      var env = ctx.createGain();
      osc.type = type;
      osc.frequency.value = frequency;
      env.gain.setValueAtTime(0.0001, when);
      env.gain.exponentialRampToValueAtTime(gain, when + Math.min(0.03, length / 4));
      env.gain.exponentialRampToValueAtTime(0.0001, when + length);
      osc.connect(env);
      env.connect(master);
      osc.start(when);
      osc.stop(when + length + 0.05);
    }
    function schedule() {
      var track = TRACKS[state.index];
      var chords = track.minor ? MINOR : MAJOR;
      var eighth = 30 / track.tempo;
      while (nextTime < ctx.currentTime + 0.25) {
        var chord = chords[Math.floor(step / 16) % chords.length];
        if (step % 16 === 0) {
          chord.forEach(function (semi) { note(freq(track.root / 2, semi), nextTime, eighth * 16, 0.05, 'sine'); });
          note(freq(track.root / 4, chord[0]), nextTime, eighth * 8, 0.09, 'sine');
        }
        var pattern = [0, 1, 2, 1, 0, 2, 1, 2];
        var tone = chord[pattern[step % 8]] + (step % 16 >= 8 ? 12 : 0);
        note(freq(track.root, tone), nextTime, eighth * 1.6, step % 4 === 0 ? 0.07 : 0.045, 'triangle');
        nextTime += eighth;
        step += 1;
      }
    }
    function level() {
      if (!master) return;
      var target = enabled && state.playing ? state.volume * 0.5 : 0.0001;
      master.gain.setTargetAtTime(target, ctx.currentTime, 0.08);
    }
    function sync() {
      if (!ctx) return;
      window.clearInterval(timer);
      if (enabled && state.playing) {
        if (ctx.state === 'suspended') ctx.resume();
        nextTime = ctx.currentTime + 0.05;
        timer = window.setInterval(schedule, 90);
        schedule();
      }
      level();
    }
    function label() {
      if (!el.sound) return;
      el.sound.setAttribute('aria-pressed', String(enabled));
      el.soundLabel.textContent = t(enabled ? 'Stop the demo tune' : 'Play a demo tune');
    }
    return {
      toggle: function () {
        var Ctx = window.AudioContext || window.webkitAudioContext;
        if (!Ctx) return;
        if (!ctx) {
          ctx = new Ctx();
          var filter = ctx.createBiquadFilter();
          filter.type = 'lowpass';
          filter.frequency.value = 2400;
          master = ctx.createGain();
          master.gain.value = 0.0001;
          master.connect(filter);
          filter.connect(ctx.destination);
        }
        enabled = !enabled;
        if (enabled && !state.playing) setPlaying(true, true);
        label();
        sync();
      },
      sync: sync,
      level: level,
      retune: function () { step = 0; },
      label: label
    };
  })();

  // ---- Clock and playback loop, only while the demo is on screen ----
  var last = 0;
  var frame = 0;
  function loop(now) {
    frame = 0;
    if (!state.visible) return;
    var dt = last ? Math.min(0.25, (now - last) / 1000) : 0;
    last = now;
    if (state.playing && !screen.classList.contains('is-seeking')) {
      state.elapsed += dt;
      var track = TRACKS[state.index];
      if (state.elapsed >= track.duration) {
        if (state.repeat) { state.elapsed = 0; audio.retune(); }
        else go(1);
      }
      renderProgress();
    }
    frame = requestAnimationFrame(loop);
  }
  function start() {
    if (frame) return;
    last = 0;
    frame = requestAnimationFrame(loop);
  }
  window.setInterval(renderClock, 10000);

  if ('IntersectionObserver' in window) {
    new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        state.visible = entry.isIntersecting;
        if (!state.visible) return;
        if (!state.started) {
          state.started = true;
          setPlaying(true, true);
        }
        start();
      });
    }, { threshold: 0.35 }).observe(screen);
  } else {
    state.visible = true;
    setPlaying(true, true);
    start();
  }

  document.addEventListener('svartifoss:languagechange', function () {
    audio.label();
    renderTrack(0);
  });

  renderClock();
  renderVolume();
  renderTrack(0);
  audio.label();
})();
