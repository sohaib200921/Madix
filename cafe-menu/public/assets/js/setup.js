(function () {
  'use strict';
  var form = document.getElementById('setup');
  var err = document.getElementById('err');
  if (!form) return;
  form.addEventListener('submit', function (e) {
    e.preventDefault();
    var btn = form.querySelector('button');
    var data = {};
    new FormData(form).forEach(function (v, k) { data[k] = String(v); });
    err.textContent = '';
    btn.disabled = true;
    fetch('/api/setup', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': form.getAttribute('data-csrf') },
      body: JSON.stringify(data),
      credentials: 'same-origin'
    }).then(function (r) {
      return r.json().catch(function () { return { ok: false, error: 'تعذّر الاتصال' }; });
    }).then(function (j) {
      if (j && j.ok) { location.href = '/panel'; return; }
      err.textContent = (j && j.error) || 'حدث خطأ';
      btn.disabled = false;
    }).catch(function () {
      err.textContent = 'تعذّر الاتصال';
      btn.disabled = false;
    });
  });
})();
