/* Stichting Ioortco i.o. – alleen ter inzage. Geen opslag in de browser. */
(function () {
  "use strict";
  var root = document.documentElement;
  var velden = 'input:not([type="button"]):not([type="submit"]):not([type="reset"]):not([type="checkbox"]):not([type="radio"]):not([type="file"]):not([type="image"]):not([type="range"]):not([type="color"]):not([type="hidden"]), textarea, [contenteditable]:not([contenteditable="false"])';
  var timer = null;

  function element(target) {
    if (!target) return null;
    if (target.nodeType === 1) return target;
    return target.parentElement || null;
  }

  function isVeld(target) {
    var el = element(target);
    return !!(el && el.closest && el.closest(velden));
  }

  function restore() {
    clearInterval(timer);
    timer = null;
    root.classList.remove("inhoud-afgeschermd");
  }

  function controleer() {
    if (!document.hidden && document.hasFocus()) restore();
  }

  function schermAf() {
    root.classList.add("inhoud-afgeschermd");
    if (!timer) {
      // Een inlogvenster kan sluiten zonder dat de browser opnieuw een focusgebeurtenis stuurt.
      timer = setInterval(controleer, 300);
    }
  }

  window.addEventListener("blur", function (e) {
    if (e.target === window || e.target === document || !e.target) schermAf();
  });
  window.addEventListener("focus", function (e) {
    if ((e.target === window || e.target === document || !e.target) && !document.hidden) restore();
  });
  document.addEventListener("visibilitychange", function () {
    if (document.hidden) schermAf();
    else controleer();
  });
  window.addEventListener("pageshow", controleer);
  document.addEventListener("focusin", function () {
    if (root.classList.contains("inhoud-afgeschermd")) controleer();
  });
  ["pointerdown", "touchstart", "keydown"].forEach(function (type) {
    document.addEventListener(type, function () {
      if (root.classList.contains("inhoud-afgeschermd") && !document.hidden) restore();
    }, { capture: true, passive: true });
  });

  ["copy", "cut", "contextmenu", "selectstart"].forEach(function (type) {
    document.addEventListener(type, function (e) {
      if (isVeld(e.target)) return;
      e.preventDefault();
      if ((type === "copy" || type === "cut") && e.clipboardData) {
        e.clipboardData.clearData();
      }
    }, true);
  });

  document.addEventListener("dragstart", function (e) {
    var el = element(e.target);
    if (!el || isVeld(el)) return;
    e.preventDefault();
  }, true);

  document.addEventListener("keydown", function (e) {
    if (!e.ctrlKey && !e.metaKey) return;
    if (e.getModifierState && e.getModifierState("AltGraph")) return;
    var key = (e.key || "").toLowerCase();
    var veld = isVeld(e.target);
    var blokkeren = ["c", "s", "p", "u", "a", "x"].indexOf(key) !== -1 ||
                    (e.ctrlKey && e.key === "Insert");
    if (!blokkeren || veld) return;
    e.preventDefault();
  }, true);

  function markeerAfbeeldingen(scope) {
    if (!scope.querySelectorAll) return;
    if (scope.matches && scope.matches("img")) scope.setAttribute("draggable", "false");
    scope.querySelectorAll("img").forEach(function (img) {
      img.setAttribute("draggable", "false");
    });
  }

  function init() {
    if (!document.querySelector(".ioortco-afdrukmelding")) {
      var melding = document.createElement("p");
      melding.className = "ioortco-afdrukmelding";
      melding.textContent = "Afdrukken is niet toegestaan";
      document.body.appendChild(melding);
    }
    markeerAfbeeldingen(document);
    if (window.MutationObserver) {
      new MutationObserver(function (mutaties) {
        mutaties.forEach(function (m) {
          m.addedNodes.forEach(function (n) {
            if (n.nodeType === 1) markeerAfbeeldingen(n);
          });
        });
      }).observe(document.body, { childList: true, subtree: true });
    }
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", init);
  else init();
})();
