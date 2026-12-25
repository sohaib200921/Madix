/*
 * «تحديد بالنقر» في صفحتي: المستخدم ينقر حقل الكود ثم زر الدخول داخل صفحته، فيُكتب محدّد كل منهما.
 * اختيار العنصر وكتابة المحدّد بقواعد صفحة الموقع نفسها (hotspot-page.js)، فتكون النتيجة واحدة في الاثنين.
 * سكربتات الصفحة موقوفة أثناء التحديد (PageView.kt)، والنتيجة تصل التطبيق عبر MadixPick.picked.
 */
(function (window, document) {
    'use strict';
    if (window.madixPicking) { return; }
    window.madixPicking = true;
    var CANDIDATES = 'input, textarea, button, a, [onclick], [role="button"]';
    var TYPING = /^(text|tel|number|email|search|password|)$/;
    var IDENT = /^[A-Za-z][\w-]*$/;
    var step = 'code';
    var code = null;

    function all(sel, root) {
        return Array.prototype.slice.call((root || document).querySelectorAll(sel));
    }

    function kind(el) {
        var tag = el.tagName;
        if (tag === 'TEXTAREA') { return 'typing'; }
        if (tag === 'INPUT') {
            var t = (el.getAttribute('type') || '').toLowerCase();
            if (t === 'hidden') { return ''; }
            if (TYPING.test(t)) { return 'typing'; }
            return /^(submit|button|image|reset)$/.test(t) ? 'button' : '';
        }
        return tag === 'SELECT' ? '' : 'other';
    }

    function fits(el) {
        var k = kind(el);
        return k !== '' && (step === 'code' ? k === 'typing' : step === 'submit' && k !== 'typing');
    }

    /** معرّف العنصر أو اسمه إن صلح للمحدّد؛ من الخاصية نفسها: حقل اسمه id داخل نموذج يحجب form.id */
    function ident(el, attr) {
        var v = el.getAttribute(attr) || '';
        return IDENT.test(v) ? v : '';
    }

    function unique(sel) {
        try { return document.querySelectorAll(sel).length === 1; } catch (e) { return false; }
    }

    function selectorFor(el) {
        var id = ident(el, 'id');
        if (id && unique('#' + id)) { return '#' + id; }
        var tag = el.tagName.toLowerCase();
        var name = ident(el, 'name');
        if (name) {
            var byName = tag + '[name="' + name + '"]';
            if (unique(byName)) { return byName; }
            if (el.form) {
                var formId = ident(el.form, 'id');
                var formName = ident(el.form, 'name');
                var inForm = formId && unique('#' + formId) ? '#' + formId : '';
                if (!inForm && formName && unique('form[name="' + formName + '"]')) { inForm = 'form[name="' + formName + '"]'; }
                if (inForm && unique(inForm + ' ' + byName)) { return inForm + ' ' + byName; }
            }
        }
        var cls = (el.getAttribute('class') || '').trim().split(/\s+/).filter(function (c) { return IDENT.test(c); });
        for (var k = 1; k <= Math.min(3, cls.length); k++) {
            var byClass = tag + '.' + cls.slice(0, k).join('.');
            if (unique(byClass)) { return byClass; }
        }
        var parts = [];
        for (var n = el; n && n.nodeType === 1 && n !== document.body && n !== document.documentElement; n = n.parentElement) {
            var above = n !== el ? ident(n, 'id') : '';
            if (above && unique('#' + above)) { parts.unshift('#' + above); break; }
            var i = 1;
            for (var s = n.previousElementSibling; s; s = s.previousElementSibling) { if (s.tagName === n.tagName) { i++; } }
            parts.unshift(n.tagName.toLowerCase() + ':nth-of-type(' + i + ')');
        }
        if (parts.length && parts[0].charAt(0) !== '#') { parts.unshift('body'); }
        return parts.join(' > ');
    }

    /** ما يصلح لهذه الخطوة بإطار متقطع، فيظهر للمستخدم أين ينقر */
    function mark() {
        all('[data-mdx]').forEach(function (el) { el.removeAttribute('data-mdx'); });
        all(CANDIDATES, document.body).forEach(function (el) { if (fits(el)) { el.setAttribute('data-mdx', ''); } });
    }

    /** العنصر المقصود بالنقر: نفسه أو ما يحويه، أو حقل التسمية المنقورة */
    function near(el) {
        var label = el.closest('label');
        if (label && label.control && fits(label.control)) { return label.control; }
        for (el = el.closest(CANDIDATES); el; el = el.parentElement && el.parentElement.closest(CANDIDATES)) {
            if (fits(el)) { return el; }
        }
        return null;
    }

    /** ما تحت الإصبع من الأعلى إلى الأسفل: طبقة شفافة فوق النموذج لا تمنع تحديده */
    function target(e) {
        var list = [e.target].concat(document.elementsFromPoint ? Array.prototype.slice.call(document.elementsFromPoint(e.clientX, e.clientY)) : []);
        for (var i = 0; i < list.length; i++) {
            var el = list[i] && list[i].closest ? near(list[i]) : null;
            if (el) { return el; }
        }
        return null;
    }

    function done(el) {
        el.setAttribute('data-mdx-done', step);
        var out = { step: step, selector: selectorFor(el) };
        if (step === 'code') {
            code = el;
            out.form = el.form ? selectorFor(el.form) : '';
            step = 'submit';
        } else {
            var pw = el.form ? el.form.querySelector('input[type="password"]') : null;
            if (!pw && code && code.form) { pw = code.form.querySelector('input[type="password"]'); }
            out.password = pw ? selectorFor(pw) : '';
            step = 'done';
        }
        mark();
        window.MadixPick.picked(JSON.stringify(out));
    }

    var style = document.createElement('style');
    style.textContent = '[data-mdx]{outline:2px dashed #2453d6!important;outline-offset:2px!important}'
        + '[data-mdx-done="code"]{outline:3px solid #12b76a!important;outline-offset:2px!important}'
        + '[data-mdx-done="submit"]{outline:3px solid #f79009!important;outline-offset:2px!important}';
    (document.head || document.documentElement).appendChild(style);

    // العناصر المعطّلة لا يصلها النقر، والحقول لا تفتح لوحة المفاتيح
    all('[disabled]').forEach(function (el) { el.removeAttribute('disabled'); });
    all('input, textarea').forEach(function (el) { el.readOnly = true; });

    document.addEventListener('click', function (e) {
        e.preventDefault();
        e.stopImmediatePropagation();
        var el = step === 'done' ? null : target(e);
        if (el) { done(el); }
    }, true);
    ['mousedown', 'submit', 'contextmenu'].forEach(function (type) {
        document.addEventListener(type, function (e) { e.preventDefault(); }, true);
    });
    mark();
})(window, document);
