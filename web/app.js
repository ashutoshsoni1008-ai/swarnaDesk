/* =========================================================================
- SwarnaDesk Standalone Offline Web App (IndexedDB + localStorage)
- Enhanced: Smart Stock Auto-Deduction, Customer Full Profile & History,
-           Girvi Live Webcam/Import Photo & Fingerprint Capture
- ========================================================================= */
(() => {
  'use strict';

  const DB_NAME = 'SwarnaDeskDB';
  const DB_VERSION = 1;
  const STORE_NAME = 'state';
  const STATE_KEY = 'swarnadesk_bundle_v1';
  const LANG_KEY = 'swarnadesk_lang_v1';

  const DEFAULT_SETTINGS = () => ({
    shopName: 'Ashutosh Jewellers',
    tagline: 'BIS Hallmarked Gold & Silver Showroom',
    ownerName: 'Ashutosh Soni',
    phone: '',
    gstin: '',
    address: 'Cement Road, Pipariya, MP',
    invoicePrefix: 'AJ',
    nextInvoiceNumber: 1001,
    defaultGstPercent: 3.0,
    defaultMakingPercent: 10.0,
    gold24kPer10g: 131300,
    silver999PerKg: 94500,
    purity22kFactor: 0.9167,
    purity20kFactor: 0.8333,
    purity18kFactor: 0.75,
    purity14kFactor: 0.585,
    silver925Factor: 0.925,
    indiaBullionPremiumPercent: 9.5,
    autoSyncRates: false,
    lastRateSyncEpochMs: 0,
    rateSourceLabel: 'Manual Shop Rate',
    posterTheme: 'ROYAL_MAROON',
    posterHeadline: "TODAY'S LIVE GOLD & SILVER RATES",
    posterFooterNote: 'BIS HUID Hallmarked Jewellery • 100% Buyback Guarantee',
    show24k: true,
    show22k: true,
    show20k: true,
    show18k: true,
    show14k: false,
    showSilver: true,
    showGstNote: true,
    showHallmarkBadge: true,
    showMakingNote: true,
    notifyGirviDue: true,
    notifyRateReminders: true,
    autoCloudBackup: false
  });

  const DEFAULT_STATE = () => ({
    settings: DEFAULT_SETTINGS(),
    customers: [],
    inventory: [],
    invoices: [],
    girviLoans: []
  });

  // -------------------------------------------------------------------------
  // Bilingual Dictionary (English + Hindi)
  // -------------------------------------------------------------------------
  const I18N = {
    en: {
      brandSub: 'Offline Jeweller Desk',
      offlineReady: 'Offline Ready · Local DB',
      navDesk: 'Desk & Poster',
      navBilling: 'GST Bills',
      navGirvi: 'Girvi',
      navInventory: 'Stock',
      navReports: 'Reports',
      navCustomers: 'Customers',
      navSettings: 'Settings',
      installTitle: 'Install SwarnaDesk as a Standalone App',
      installSub: 'Works 100% offline on Windows Desktop & Android Mobile.',
      installBtn: 'Install App',
      later: 'Later',
      liveRatesTitle: 'Live Gold & Silver Board',
      syncLive: 'Sync Online Rate',
      syncing: 'Syncing...',
      saveRates: 'Save Shop Rates',
      gold24kLabel: '24K Gold (₹ / 10g)',
      silver999Label: '999 Silver (₹ / kg)',
      todaySales: "Today's Sales",
      activeGirvi: 'Active Girvi',
      stockValue: 'Stock Value',
      totalUdhaar: 'Total Udhaar',
      posterStudio: 'Editable Rate Poster Studio',
      downloadPoster: 'Download HD Poster PNG',
      posterTheme: 'Poster Theme',
      headline: 'Headline',
      footerNote: 'Footer Note',
      newInvoice: '+ New GST Bill',
      newGirvi: '+ New Girvi Loan',
      addStock: '+ Add Ornament',
      addCustomer: '+ Add Customer',
      searchPlaceholder: 'Search name, phone, bill #, ticket...',
      all: 'All',
      active: 'Active',
      overdue: 'Overdue',
      redeemed: 'Redeemed',
      paid: 'Paid',
      partial: 'Partial',
      unpaid: 'Unpaid',
      inStock: 'In Stock',
      sold: 'Sold',
      print: 'Print / PDF',
      delete: 'Delete',
      cancel: 'Cancel',
      save: 'Save',
      close: 'Close',
      backupHeading: 'USB Pendrive / Full JSON Backup & Restore',
      backupDesc: 'Export your complete shop database (Settings, Rates, Customers, Inventory, GST Bills & Girvi Loans) into a single .json file. Compatible with SwarnaDesk Android APK and Windows PC.',
      exportBackup: 'Export Backup (.json)',
      importBackup: 'Import / Restore (.json)',
      shopProfile: 'Shop Profile & GST Defaults',
      purityMultipliers: 'Purity Multipliers & Spot Settings',
      languageTitle: 'App Language / भाषा',
      noRecords: 'No records yet. Tap the button above to create your first entry.'
    },
    hi: {
      brandSub: 'ऑफ़लाइन ज्वेलर्स डेस्क',
      offlineReady: 'ऑफ़लाइन तैयार · लोकल डेटा',
      navDesk: 'डेस्क व पोस्टर',
      navBilling: 'GST बिल',
      navGirvi: 'गिरवी',
      navInventory: 'स्टॉक',
      navReports: 'रिपोर्ट्स',
      navCustomers: 'ग्राहक',
      navSettings: 'सेटिंग्स',
      installTitle: 'SwarnaDesk को स्टैंडअलोन ऐप की तरह इंस्टॉल करें',
      installSub: 'Windows लैपटॉप और Android मोबाइल पर 100% ऑफ़लाइन चलता है।',
      installBtn: 'ऐप इंस्टॉल करें',
      later: 'बाद में',
      liveRatesTitle: 'लाइव सोना-चाँदी भाव बोर्ड',
      syncLive: 'ऑनलाइन भाव लाएँ',
      syncing: 'अपडेट हो रहा है...',
      saveRates: 'भाव सेव करें',
      gold24kLabel: '24K सोना (₹ / 10 ग्राम)',
      silver999Label: '999 चाँदी (₹ / किलो)',
      todaySales: 'आज की बिक्री',
      activeGirvi: 'सक्रिय गिरवी',
      stockValue: 'स्टॉक मूल्य',
      totalUdhaar: 'कुल उधार',
      posterStudio: 'एडिटेबल रेट पोस्टर स्टूडियो',
      downloadPoster: 'HD पोस्टर PNG डाउनलोड करें',
      posterTheme: 'पोस्टर थीम',
      headline: 'शीर्षक (Headline)',
      footerNote: 'फुटर नोट',
      newInvoice: '+ नया GST बिल',
      newGirvi: '+ नई गिरवी एंट्री',
      addStock: '+ नया गहना जोड़ें',
      addCustomer: '+ नया ग्राहक',
      searchPlaceholder: 'नाम, फ़ोन, बिल नं. या टिकट खोजें...',
      all: 'सभी',
      active: 'सक्रिय',
      overdue: 'ओवरड्यू',
      redeemed: 'छुड़ाई गई',
      paid: 'भुगतान पूर्ण',
      partial: 'आंशिक',
      unpaid: 'बकाया',
      inStock: 'स्टॉक में',
      sold: 'बिक चुका',
      print: 'प्रिंट / PDF',
      delete: 'हटाएँ',
      cancel: 'रद्द करें',
      save: 'सेव करें',
      close: 'बंद करें',
      backupHeading: 'USB पेनड्राइव / पूरा JSON बैकअप व रीस्टोर',
      backupDesc: 'अपनी दुकान का पूरा डेटा (सेटिंग्स, भाव, ग्राहक, स्टॉक, GST बिल और गिरवी) एक .json फ़ाइल में सेव करें। यह फ़ाइल Android ऐप और Windows PC दोनों में काम करती है।',
      exportBackup: 'बैकअप निकालें (.json)',
      importBackup: 'बैकअप रीस्टोर करें (.json)',
      shopProfile: 'दुकान प्रोफ़ाइल व GST सेटिंग्स',
      purityMultipliers: 'शुद्धता गुणांक (Purity Factors)',
      languageTitle: 'ऐप भाषा / App Language',
      noRecords: 'अभी कोई रिकॉर्ड नहीं है। ऊपर दिए बटन से पहली एंट्री जोड़ें।'
    }
  };

  let state = DEFAULT_STATE();
  let lang = localStorage.getItem(LANG_KEY) === 'hi' ? 'hi' : 'en';
  let activeTab = 'desk';
  let activeWebcamStream = null;
  let uiFilters = {
    billingSearch: '',
    billingFilter: 'ALL',
    girviSearch: '',
    girviFilter: 'ACTIVE',
    inventorySearch: '',
    inventoryFilter: 'IN_STOCK',
    customerSearch: '',
    reportPeriod: 'TODAY'
  };
  let deferredInstallPrompt = null;
  let toastTimer = null;

  // -------------------------------------------------------------------------
  // IndexedDB + localStorage Dual Persistence
  // -------------------------------------------------------------------------
  function openDb() {
    return new Promise((resolve, reject) => {
      if (!('indexedDB' in window)) return reject(new Error('No IndexedDB'));
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains(STORE_NAME)) {
          db.createObjectStore(STORE_NAME);
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }

  async function loadState() {
    let loaded = null;
    try {
      const db = await openDb();
      loaded = await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readonly');
        const req = tx.objectStore(STORE_NAME).get(STATE_KEY);
        req.onsuccess = () => resolve(req.result || null);
        req.onerror = () => reject(req.error);
      });
    } catch (_) {}
    if (!loaded) {
      try {
        const raw = localStorage.getItem(STATE_KEY);
        if (raw) loaded = JSON.parse(raw);
      } catch (_) {}
    }
    if (loaded && typeof loaded === 'object') {
      state = normalizeState(loaded);
    } else {
      state = DEFAULT_STATE();
    }
  }

  async function persistState() {
    const payload = JSON.parse(JSON.stringify(state));
    try {
      localStorage.setItem(STATE_KEY, JSON.stringify(payload));
    } catch (_) {}
    try {
      const db = await openDb();
      await new Promise((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).put(payload, STATE_KEY);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
    } catch (_) {}
  }

  function normalizeState(raw) {
    const def = DEFAULT_SETTINGS();
    const s = Object.assign({}, def, raw.settings || {});
    return {
      settings: s,
      customers: Array.isArray(raw.customers) ? raw.customers.map(c => Object.assign({ id: uid(), name: '', phone: '', address: '', gstinOrPan: '', notes: '', openingBalance: 0 }, c)) : [],
      inventory: Array.isArray(raw.inventory) ? raw.inventory.map(i => Object.assign({ id: uid(), sku: '', huid: '', name: '', category: 'Ring', metalType: 'GOLD', purityLabel: '22K', grossWeightGrams: 0, stoneWeightGrams: 0, netWeightGrams: 0, makingChargeType: 'PERCENT', makingChargeValue: 10, stoneCharge: 0, quantity: 1, status: 'IN_STOCK', photoUri: '' }, i)) : [],
      invoices: Array.isArray(raw.invoices) ? raw.invoices.map(inv => Object.assign({ id: uid(), invoiceNumber: '', customerId: '', customerName: '', customerPhone: '', customerGstin: '', invoiceDateEpochMs: Date.now(), lineItems: [], subtotal: 0, gstPercent: 3, gstAmount: 0, discountAmount: 0, oldGoldDeduction: 0, grandTotal: 0, amountPaid: 0, balanceDue: 0, paymentMode: 'CASH', paymentStatus: 'PAID', notes: '' }, inv)) : [],
      girviLoans: Array.isArray(raw.girviLoans) ? raw.girviLoans.map(g => Object.assign({ id: uid(), ticketNumber: '', customerId: '', customerName: '', customerPhone: '', customerAddress: '', itemDescription: '', packetNumber: '', metalType: 'GOLD', purityLabel: '22K', grossWeightGrams: 0, netWeightGrams: 0, principalAmount: 0, monthlyInterestRate: 2, interestMode: 'SIMPLE', startDateEpochMs: Date.now(), dueDateEpochMs: Date.now() + 90 * 86400000, totalInterestPaid: 0, principalRepaid: 0, repaymentHistory: [], status: 'ACTIVE', redeemedDateEpochMs: 0, photoUri: '', fingerprintUri: '', notes: '' }, g)) : []
    };
  }

  // -------------------------------------------------------------------------
  // Helpers, Image Compression & Financial Calculators
  // -------------------------------------------------------------------------
  const t = (key) => (I18N[lang] && I18N[lang][key]) || I18N.en[key] || key;
  const uid = () => 'id_' + Date.now().toString(36) + '_' + Math.random().toString(36).slice(2, 8);
  const num = (v, fallback = 0) => {
    const n = Number(v);
    return Number.isFinite(n) ? n : fallback;
  };
  const esc = (s) => String(s == null ? '' : s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

  function compressImageDataUrl(dataUrl, maxDim = 420, quality = 0.72) {
    return new Promise((resolve) => {
      const img = new Image();
      img.onload = () => {
        let w = img.width;
        let h = img.height;
        if (w > maxDim || h > maxDim) {
          if (w > h) { h = Math.round((h * maxDim) / w); w = maxDim; }
          else { w = Math.round((w * maxDim) / h); h = maxDim; }
        }
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL('image/jpeg', quality));
      };
      img.onerror = () => resolve(dataUrl);
      img.src = dataUrl;
    });
  }

  function readFileAsCompressedDataUrl(file, maxDim = 420) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = async () => {
        const compressed = await compressImageDataUrl(String(reader.result || ''), maxDim, 0.72);
        resolve(compressed);
      };
      reader.onerror = reject;
      reader.readAsDataURL(file);
    });
  }

  function formatInr(amount) {
    const rounded = Math.round(num(amount));
    const neg = rounded < 0;
    const s = String(Math.abs(rounded));
    let out = s;
    if (s.length > 3) {
      const last3 = s.slice(-3);
      const rest = s.slice(0, -3).replace(/\B(?=(\d{2})+(?!\d))/g, ',');
      out = rest + ',' + last3;
    }
    return (neg ? '-₹' : '₹') + out;
  }

  function formatGrams(g) {
    return num(g).toFixed(2) + 'g';
  }

  function formatDate(ms) {
    if (!ms) return '—';
    const d = new Date(ms);
    return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 3200);
  }

  function ratePer10g(s, purity) {
    const g24 = num(s.gold24kPer10g);
    switch (purity) {
      case '24K': return g24;
      case '22K': return g24 * num(s.purity22kFactor, 0.9167);
      case '20K': return g24 * num(s.purity20kFactor, 0.8333);
      case '18K': return g24 * num(s.purity18kFactor, 0.75);
      case '14K': return g24 * num(s.purity14kFactor, 0.585);
      case '999': return num(s.silver999PerKg) / 100.0;
      case '925': return (num(s.silver999PerKg) * num(s.silver925Factor, 0.925)) / 100.0;
      default: return g24 * num(s.purity22kFactor, 0.9167);
    }
  }

  function ratePerGram(s, metalType, purity) {
    if (metalType === 'SILVER') {
      const kg = num(s.silver999PerKg);
      return purity === '925' ? (kg * num(s.silver925Factor, 0.925)) / 1000.0 : kg / 1000.0;
    }
    return ratePer10g(s, purity) / 10.0;
  }

  function computeGirviSnapshot(loan, asOfMs = Date.now()) {
    const start = num(loan.startDateEpochMs, asOfMs);
    const effectiveEnd = loan.status === 'REDEEMED' && loan.redeemedDateEpochMs > 0 ? loan.redeemedDateEpochMs : asOfMs;
    const daysElapsed = Math.max(0, Math.floor((effectiveEnd - start) / 86400000));
    const months = Math.max(daysElapsed / 30.0, 1.0 / 30.0);
    const outstandingPrincipal = Math.max(0, num(loan.principalAmount) - num(loan.principalRepaid));
    const r = num(loan.monthlyInterestRate) / 100.0;

    let accruedTotal = 0;
    if (loan.interestMode === 'COMPOUND') {
      const fullMonths = Math.floor(daysElapsed / 30);
      const remDays = daysElapsed - fullMonths * 30;
      const compounded = outstandingPrincipal * Math.pow(1 + r, fullMonths);
      accruedTotal = (compounded - outstandingPrincipal) + compounded * r * (remDays / 30.0);
    } else {
      accruedTotal = outstandingPrincipal * r * months;
    }
    const interestDue = Math.max(0, accruedTotal - num(loan.totalInterestPaid));
    const totalPayable = outstandingPrincipal + interestDue;
    const isOverdue = loan.status === 'ACTIVE' && num(loan.dueDateEpochMs) > 0 && asOfMs > loan.dueDateEpochMs;

    const estCollateralValue = num(loan.netWeightGrams) * ratePerGram(state.settings, loan.metalType, loan.purityLabel);
    const ltvPercent = estCollateralValue > 0 ? (outstandingPrincipal / estCollateralValue) * 100 : 0;

    return {
      daysElapsed,
      outstandingPrincipal,
      accruedTotal,
      interestDue,
      totalPayable,
      isOverdue,
      estCollateralValue,
      ltvPercent
    };
  }

  function computeStockValue(item) {
    const rpg = ratePerGram(state.settings, item.metalType, item.purityLabel);
    const metalVal = num(item.netWeightGrams) * rpg;
    const making = item.makingChargeType === 'PER_GRAM'
      ? num(item.netWeightGrams) * num(item.makingChargeValue)
      : item.makingChargeType === 'FIXED'
        ? num(item.makingChargeValue)
        : metalVal * (num(item.makingChargeValue) / 100.0);
    return (metalVal + making + num(item.stoneCharge)) * Math.max(1, num(item.quantity, 1));
  }

  // -------------------------------------------------------------------------
  // Navigation Shell
  // -------------------------------------------------------------------------
  const NAV_ITEMS = [
    { id: 'desk', icon: '✦', key: 'navDesk' },
    { id: 'billing', icon: '🧾', key: 'navBilling' },
    { id: 'girvi', icon: '🔐', key: 'navGirvi' },
    { id: 'inventory', icon: '💎', key: 'navInventory' },
    { id: 'reports', icon: '📊', key: 'navReports' },
    { id: 'customers', icon: '👥', key: 'navCustomers' },
    { id: 'settings', icon: '⚙', key: 'navSettings' }
  ];

  function renderNav() {
    document.getElementById('sidebarShopName').textContent = state.settings.shopName || 'SwarnaDesk';
    document.getElementById('sidebarBrandSub').textContent = t('brandSub');
    document.getElementById('offlineBadgeText').textContent = t('offlineReady');
    document.getElementById('installTitle').textContent = t('installTitle');
    document.getElementById('installSub').textContent = t('installSub');
    document.getElementById('btnInstallPwa').textContent = t('installBtn');
    document.getElementById('btnDismissInstall').textContent = t('later');

    document.getElementById('btnLangEn').classList.toggle('active', lang === 'en');
    document.getElementById('btnLangHi').classList.toggle('active', lang === 'hi');

    const desktopNav = document.getElementById('desktopNav');
    desktopNav.innerHTML = NAV_ITEMS.map(item => `
      <button type="button" class="nav-btn ${activeTab === item.id ? 'active' : ''}" data-nav="${item.id}">
        <span>${item.icon}</span>
        <span>${esc(t(item.key))}</span>
      </button>
    `).join('');

    const mobileTabs = NAV_ITEMS.filter(n => ['desk', 'billing', 'girvi', 'inventory', 'settings'].includes(n.id));
    const mobileNav = document.getElementById('mobileNav');
    mobileNav.innerHTML = mobileTabs.map(item => `
      <button type="button" class="${activeTab === item.id ? 'active' : ''}" data-nav="${item.id}">
        <div style="font-size:16px;">${item.icon}</div>
        <div>${esc(t(item.key))}</div>
      </button>
    `).join('');

    document.querySelectorAll('[data-nav]').forEach(btn => {
      btn.addEventListener('click', () => {
        activeTab = btn.getAttribute('data-nav');
        renderAll();
      });
    });
  }

  function renderAll() {
    renderNav();
    const root = document.getElementById('appMain');
    switch (activeTab) {
      case 'desk': renderDesk(root); break;
      case 'billing': renderBilling(root); break;
      case 'girvi': renderGirvi(root); break;
      case 'inventory': renderInventory(root); break;
      case 'reports': renderReports(root); break;
      case 'customers': renderCustomers(root); break;
      case 'settings': renderSettings(root); break;
      default: renderDesk(root);
    }
  }

  // -------------------------------------------------------------------------
  // 1. DESK & EDITABLE RATE POSTER STUDIO
  // -------------------------------------------------------------------------
  function renderDesk(root) {
    const s = state.settings;
    const todayStart = new Date();
    todayStart.setHours(0, 0, 0, 0);
    const todayInvoices = state.invoices.filter(i => num(i.invoiceDateEpochMs) >= todayStart.getTime());
    const todaySales = todayInvoices.reduce((acc, i) => acc + num(i.grandTotal), 0);
    const activeLoans = state.girviLoans.filter(g => g.status === 'ACTIVE');
    const overdueCount = activeLoans.filter(g => computeGirviSnapshot(g).isOverdue).length;
    const activeGirviPrincipal = activeLoans.reduce((acc, g) => acc + Math.max(0, num(g.principalAmount) - num(g.principalRepaid)), 0);
    const inStockItems = state.inventory.filter(i => i.status === 'IN_STOCK');
    const totalStockVal = inStockItems.reduce((acc, i) => acc + computeStockValue(i), 0);
    const totalUdhaar = state.customers.reduce((acc, c) => acc + num(c.openingBalance), 0) + state.invoices.reduce((acc, i) => acc + Math.max(0, num(i.balanceDue)), 0);

    const r24 = ratePer10g(s, '24K');
    const r22 = ratePer10g(s, '22K');
    const r20 = ratePer10g(s, '20K');
    const r18 = ratePer10g(s, '18K');
    const r14 = ratePer10g(s, '14K');

    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(s.shopName)}</h1>
          <p>${esc(s.tagline)} · ${esc(formatDate(Date.now()))}</p>
        </div>
        <div class="row">
          <button type="button" class="btn btn-outline btn-sm" id="deskQuickReports">📊 ${esc(t('navReports'))}</button>
          <button type="button" class="btn btn-outline btn-sm" id="deskQuickCustomers">👥 ${esc(t('navCustomers'))}</button>
          <button type="button" class="btn btn-primary btn-sm" id="deskQuickBill">${esc(t('newInvoice'))}</button>
        </div>
      </div>

      <div class="kpi-grid">
        <div class="kpi-card" style="background:var(--emerald-soft);" data-jump="billing">
          <div class="k-lbl">${esc(t('todaySales'))}</div>
          <div class="k-val mono" style="color:var(--emerald);">${formatInr(todaySales)}</div>
          <div class="k-sub">${todayInvoices.length} bills today</div>
        </div>
        <div class="kpi-card" style="background:${overdueCount > 0 ? 'var(--crimson-soft)' : 'var(--gold-soft)'};" data-jump="girvi">
          <div class="k-lbl">${esc(t('activeGirvi'))}</div>
          <div class="k-val mono" style="color:${overdueCount > 0 ? 'var(--crimson)' : 'var(--gold)'};">${formatInr(activeGirviPrincipal)}</div>
          <div class="k-sub">${activeLoans.length} active${overdueCount ? ` · ${overdueCount} overdue!` : ''}</div>
        </div>
        <div class="kpi-card" style="background:var(--surface);" data-jump="inventory">
          <div class="k-lbl">${esc(t('stockValue'))}</div>
          <div class="k-val mono" style="color:var(--maroon);">${formatInr(totalStockVal)}</div>
          <div class="k-sub">${inStockItems.length} ornaments in stock</div>
        </div>
        <div class="kpi-card" style="background:var(--amber-soft);" data-jump="customers">
          <div class="k-lbl">${esc(t('totalUdhaar'))}</div>
          <div class="k-val mono" style="color:var(--amber);">${formatInr(totalUdhaar)}</div>
          <div class="k-sub">${state.customers.length} customers</div>
        </div>
      </div>

      <div class="two-pane">
        <div>
          <div class="bullion-hero">
            <div class="space-between">
              <div>
                <div style="font-size:12px; color:var(--gold-bright); font-weight:700; letter-spacing:0.6px;">${esc(t('liveRatesTitle').toUpperCase())}</div>
                <div style="font-size:12px; color:#E8CED4; margin-top:2px;">Source: ${esc(s.rateSourceLabel || 'Manual Shop Rate')}</div>
              </div>
              <button type="button" class="btn btn-gold btn-sm" id="btnSyncLiveRates">⟳ ${esc(t('syncLive'))}</button>
            </div>

            <div class="rate-strip">
              <div class="rate-tile"><div class="lbl">24K (999)</div><div class="val mono">${formatInr(r24)}</div><div class="unit">per 10g</div></div>
              <div class="rate-tile"><div class="lbl">22K (916)</div><div class="val mono">${formatInr(r22)}</div><div class="unit">per 10g</div></div>
              <div class="rate-tile"><div class="lbl">20K (833)</div><div class="val mono">${formatInr(r20)}</div><div class="unit">per 10g</div></div>
              <div class="rate-tile"><div class="lbl">18K (750)</div><div class="val mono">${formatInr(r18)}</div><div class="unit">per 10g</div></div>
              <div class="rate-tile"><div class="lbl">SILVER 999</div><div class="val mono">${formatInr(s.silver999PerKg)}</div><div class="unit">per kg</div></div>
            </div>

            <div class="rate-editor-box">
              <div class="grid-2">
                <label class="field">${esc(t('gold24kLabel'))}
                  <input type="number" step="10" id="inpGold24k" value="${num(s.gold24kPer10g)}" />
                </label>
                <label class="field">${esc(t('silver999Label'))}
                  <input type="number" step="50" id="inpSilver999" value="${num(s.silver999PerKg)}" />
                </label>
              </div>
              <button type="button" class="btn btn-primary btn-full" id="btnSaveRates">✓ ${esc(t('saveRates'))}</button>
            </div>
          </div>

          <div class="card">
            <h3>Poster Customization</h3>
            <div class="grid-2">
              <label class="field">${esc(t('posterTheme'))}
                <select id="selPosterTheme">
                  <option value="ROYAL_MAROON" ${s.posterTheme === 'ROYAL_MAROON' ? 'selected' : ''}>Royal Maroon &amp; Gold</option>
                  <option value="EMERALD_GOLD" ${s.posterTheme === 'EMERALD_GOLD' ? 'selected' : ''}>Emerald Velvet</option>
                  <option value="IVORY_HERITAGE" ${s.posterTheme === 'IVORY_HERITAGE' ? 'selected' : ''}>Ivory Heritage</option>
                  <option value="OBSIDIAN_LUXE" ${s.posterTheme === 'OBSIDIAN_LUXE' ? 'selected' : ''}>Obsidian Luxe</option>
                </select>
              </label>
              <label class="field">${esc(t('headline'))}
                <input type="text" id="inpPosterHeadline" value="${esc(s.posterHeadline)}" />
              </label>
            </div>
            <label class="field">${esc(t('footerNote'))}
              <input type="text" id="inpPosterFooter" value="${esc(s.posterFooterNote)}" />
            </label>
            <div class="chip-row" style="margin-top:6px;">
              ${[
                ['show24k', '24K'], ['show22k', '22K'], ['show20k', '20K'],
                ['show18k', '18K'], ['show14k', '14K'], ['showSilver', 'Silver'],
                ['showGstNote', 'GST Note'], ['showHallmarkBadge', 'BIS Hallmark']
              ].map(([k, lbl]) => `
                <button type="button" class="chip ${s[k] ? 'active' : ''}" data-poster-toggle="${k}">${s[k] ? '✓ ' : ''}${lbl}</button>
              `).join('')}
            </div>
          </div>
        </div>

        <div class="card">
          <div class="space-between" style="margin-bottom:12px;">
            <h3 style="margin:0;">${esc(t('posterStudio'))}</h3>
            <button type="button" class="btn btn-emerald btn-sm" id="btnDownloadPoster">⬇ ${esc(t('downloadPoster'))}</button>
          </div>
          <div class="poster-preview poster-${esc(s.posterTheme || 'ROYAL_MAROON')}">
            <div style="font-size:11px; letter-spacing:1.4px; opacity:0.85; font-weight:700;">${esc(s.posterHeadline)}</div>
            <div class="serif" style="font-size:24px; font-weight:700; margin:6px 0 2px;">${esc(s.shopName)}</div>
            <div style="font-size:12px; opacity:0.85; margin-bottom:14px;">${esc(s.tagline)} · ${esc(formatDate(Date.now()))}</div>

            ${s.show24k ? `<div class="poster-row"><span><strong>24K Pure Gold</strong> (999)</span><span class="mono"><strong>${formatInr(r24)}</strong> / 10g</span></div>` : ''}
            ${s.show22k ? `<div class="poster-row"><span><strong>22K Hallmark Gold</strong> (916)</span><span class="mono"><strong>${formatInr(r22)}</strong> / 10g</span></div>` : ''}
            ${s.show20k ? `<div class="poster-row"><span><strong>20K Gold</strong> (833)</span><span class="mono"><strong>${formatInr(r20)}</strong> / 10g</span></div>` : ''}
            ${s.show18k ? `<div class="poster-row"><span><strong>18K Gold</strong> (750)</span><span class="mono"><strong>${formatInr(r18)}</strong> / 10g</span></div>` : ''}
            ${s.show14k ? `<div class="poster-row"><span><strong>14K Gold</strong> (585)</span><span class="mono"><strong>${formatInr(r14)}</strong> / 10g</span></div>` : ''}
            ${s.showSilver ? `<div class="poster-row"><span><strong>999 Fine Silver</strong></span><span class="mono"><strong>${formatInr(s.silver999PerKg)}</strong> / kg</span></div>` : ''}

            <div style="margin-top:12px; font-size:11px; opacity:0.85;">
              ${s.showGstNote ? `<span>* ${num(s.defaultGstPercent)}% GST &amp; Making Extra</span>` : ''}
              ${s.showHallmarkBadge ? `<div>✦ BIS HUID Hallmarked Jewellery</div>` : ''}
              <div style="margin-top:6px; font-weight:600;">${esc(s.posterFooterNote)}</div>
              ${s.phone || s.address ? `<div style="margin-top:4px;">${esc([s.address, s.phone].filter(Boolean).join(' • '))}</div>` : ''}
            </div>
          </div>
        </div>
      </div>
    `;

    document.querySelectorAll('[data-jump]').forEach(el => {
      el.addEventListener('click', () => {
        activeTab = el.getAttribute('data-jump');
        renderAll();
      });
    });
    document.getElementById('deskQuickReports').addEventListener('click', () => { activeTab = 'reports'; renderAll(); });
    document.getElementById('deskQuickCustomers').addEventListener('click', () => { activeTab = 'customers'; renderAll(); });
    document.getElementById('deskQuickBill').addEventListener('click', () => openNewInvoiceModal());

    document.getElementById('btnSaveRates').addEventListener('click', async () => {
      const g = num(document.getElementById('inpGold24k').value, s.gold24kPer10g);
      const sv = num(document.getElementById('inpSilver999').value, s.silver999PerKg);
      if (g <= 0 || sv <= 0) return showToast('Enter valid positive rates.');
      state.settings.gold24kPer10g = g;
      state.settings.silver999PerKg = sv;
      state.settings.rateSourceLabel = 'Manual Shop Rate';
      state.settings.lastRateSyncEpochMs = Date.now();
      await persistState();
      showToast('Live rates updated & saved offline!');
      renderAll();
    });

    document.getElementById('btnSyncLiveRates').addEventListener('click', syncLiveSpotRates);

    document.getElementById('selPosterTheme').addEventListener('change', async (e) => {
      state.settings.posterTheme = e.target.value;
      await persistState();
      renderAll();
    });
    document.getElementById('inpPosterHeadline').addEventListener('change', async (e) => {
      state.settings.posterHeadline = e.target.value;
      await persistState();
      renderAll();
    });
    document.getElementById('inpPosterFooter').addEventListener('change', async (e) => {
      state.settings.posterFooterNote = e.target.value;
      await persistState();
      renderAll();
    });
    document.querySelectorAll('[data-poster-toggle]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const key = btn.getAttribute('data-poster-toggle');
        state.settings[key] = !state.settings[key];
        await persistState();
        renderAll();
      });
    });

    document.getElementById('btnDownloadPoster').addEventListener('click', downloadPosterPng);
  }

  async function syncLiveSpotRates() {
    const btn = document.getElementById('btnSyncLiveRates');
    if (btn) { btn.disabled = true; btn.textContent = t('syncing'); }
    try {
      const [goldRes, silverRes, fxRes] = await Promise.all([
        fetch('https://api.gold-api.com/price/XAU'),
        fetch('https://api.gold-api.com/price/XAG'),
        fetch('https://open.er-api.com/v6/latest/USD')
      ]);
      if (!goldRes.ok || !silverRes.ok || !fxRes.ok) throw new Error('Network error');
      const [gJson, sJson, fxJson] = await Promise.all([goldRes.json(), silverRes.json(), fxRes.json()]);
      const inrPerUsd = num(fxJson?.rates?.INR, 84.5);
      const prem = 1 + num(state.settings.indiaBullionPremiumPercent, 9.5) / 100.0;
      const gold10g = Math.round(((num(gJson.price) / 31.1034768) * 10 * inrPerUsd * prem) / 10) * 10;
      const silverKg = Math.round(((num(sJson.price) / 31.1034768) * 1000 * inrPerUsd * prem) / 50) * 50;
      if (gold10g > 10000 && silverKg > 10000) {
        state.settings.gold24kPer10g = gold10g;
        state.settings.silver999PerKg = silverKg;
        state.settings.lastRateSyncEpochMs = Date.now();
        state.settings.rateSourceLabel = 'Live Spot + India Bullion Premium';
        await persistState();
        showToast(`Synced: 24K ${formatInr(gold10g)}/10g · Silver ${formatInr(silverKg)}/kg`);
        renderAll();
      } else {
        throw new Error('Unexpected rate response');
      }
    } catch (_) {
      showToast('Offline mode: Could not fetch live spot rates. Edit rates manually anytime.');
      if (btn) { btn.disabled = false; btn.textContent = '⟳ ' + t('syncLive'); }
    }
  }

  function downloadPosterPng() {
    const s = state.settings;
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1350;
    const ctx = canvas.getContext('2d');

    const palettes = {
      ROYAL_MAROON: { bg1: '#5B1325', bg2: '#23060E', text: '#FFF8EC', accent: '#E6C36A', card: 'rgba(255,255,255,0.10)' },
      EMERALD_GOLD: { bg1: '#0E4D37', bg2: '#052116', text: '#FFF8EC', accent: '#E6C36A', card: 'rgba(255,255,255,0.10)' },
      IVORY_HERITAGE: { bg1: '#FDF8EE', bg2: '#F0DFBF', text: '#34131B', accent: '#9E6E0B', card: 'rgba(91,19,37,0.08)' },
      OBSIDIAN_LUXE: { bg1: '#1E1C22', bg2: '#09080B', text: '#FFF8EC', accent: '#E6C36A', card: 'rgba(255,255,255,0.09)' }
    };
    const p = palettes[s.posterTheme] || palettes.ROYAL_MAROON;

    const grad = ctx.createLinearGradient(0, 0, 1080, 1350);
    grad.addColorStop(0, p.bg1);
    grad.addColorStop(1, p.bg2);
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, 1080, 1350);

    ctx.strokeStyle = p.accent;
    ctx.lineWidth = 6;
    ctx.strokeRect(36, 36, 1008, 1278);
    ctx.lineWidth = 2;
    ctx.strokeRect(52, 52, 976, 1246);

    ctx.textAlign = 'center';
    ctx.fillStyle = p.accent;
    ctx.font = 'bold 26px system-ui, sans-serif';
    ctx.fillText(s.posterHeadline || "TODAY'S LIVE GOLD & SILVER RATES", 540, 126);

    ctx.fillStyle = p.text;
    ctx.font = 'bold 58px Georgia, serif';
    ctx.fillText(s.shopName || 'Ashutosh Jewellers', 540, 210);

    ctx.font = '26px system-ui, sans-serif';
    ctx.fillStyle = p.accent;
    ctx.fillText((s.tagline || '') + '  •  ' + formatDate(Date.now()), 540, 260);

    const rows = [];
    if (s.show24k) rows.push(['24K Pure Gold (999)', formatInr(ratePer10g(s, '24K')) + ' / 10g']);
    if (s.show22k) rows.push(['22K Hallmark Gold (916)', formatInr(ratePer10g(s, '22K')) + ' / 10g']);
    if (s.show20k) rows.push(['20K Gold (833)', formatInr(ratePer10g(s, '20K')) + ' / 10g']);
    if (s.show18k) rows.push(['18K Gold (750)', formatInr(ratePer10g(s, '18K')) + ' / 10g']);
    if (s.show14k) rows.push(['14K Gold (585)', formatInr(ratePer10g(s, '14K')) + ' / 10g']);
    if (s.showSilver) rows.push(['999 Fine Silver', formatInr(s.silver999PerKg) + ' / kg']);

    let y = 330;
    const rowH = 104;
    rows.forEach(([label, val]) => {
      ctx.fillStyle = p.card;
      ctx.beginPath();
      ctx.roundRect(96, y, 888, rowH - 14, 18);
      ctx.fill();
      ctx.strokeStyle = p.accent;
      ctx.lineWidth = 1.5;
      ctx.stroke();

      ctx.textAlign = 'left';
      ctx.fillStyle = p.text;
      ctx.font = 'bold 34px system-ui, sans-serif';
      ctx.fillText(label, 134, y + 57);

      ctx.textAlign = 'right';
      ctx.fillStyle = p.accent;
      ctx.font = 'bold 38px Consolas, monospace';
      ctx.fillText(val, 946, y + 57);
      y += rowH + 10;
    });

    ctx.textAlign = 'center';
    ctx.fillStyle = p.text;
    let fy = Math.max(y + 40, 1110);
    if (s.showGstNote) {
      ctx.font = '24px system-ui, sans-serif';
      ctx.fillText(`* ${num(s.defaultGstPercent)}% GST & Making Charges Extra`, 540, fy);
      fy += 42;
    }
    if (s.showHallmarkBadge) {
      ctx.fillStyle = p.accent;
      ctx.font = 'bold 26px system-ui, sans-serif';
      ctx.fillText('✦ BIS HUID HALLMARKED JEWELLERY ✦', 540, fy);
      fy += 44;
    }
    ctx.fillStyle = p.text;
    ctx.font = 'bold 24px system-ui, sans-serif';
    ctx.fillText(s.posterFooterNote || '', 540, fy);
    fy += 38;
    const contact = [s.address, s.phone].filter(Boolean).join(' • ');
    if (contact) {
      ctx.font = '22px system-ui, sans-serif';
      ctx.fillText(contact, 540, fy);
    }

    const link = document.createElement('a');
    link.download = `Rate_Poster_${new Date().toISOString().slice(0, 10)}.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
    showToast('HD Rate Poster PNG downloaded!');
  }

  // -------------------------------------------------------------------------
  // 2. GST BILLING MODULE (WITH SMART STOCK DEDUCTION & RETURN)
  // -------------------------------------------------------------------------
  function renderBilling(root) {
    const q = uiFilters.billingSearch.toLowerCase();
    const list = state.invoices
      .slice()
      .sort((a, b) => num(b.invoiceDateEpochMs) - num(a.invoiceDateEpochMs))
      .filter(inv => {
        if (uiFilters.billingFilter !== 'ALL' && inv.paymentStatus !== uiFilters.billingFilter) return false;
        if (!q) return true;
        return (inv.invoiceNumber || '').toLowerCase().includes(q)
          || (inv.customerName || '').toLowerCase().includes(q)
          || (inv.customerPhone || '').toLowerCase().includes(q);
      });

    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(t('navBilling'))}</h1>
          <p>${state.invoices.length} invoices stored locally</p>
        </div>
        <button type="button" class="btn btn-primary" id="btnNewInvoice">${esc(t('newInvoice'))}</button>
      </div>

      <div class="card">
        <div class="space-between" style="margin-bottom:10px;">
          <input type="search" id="inpBillSearch" placeholder="${esc(t('searchPlaceholder'))}" value="${esc(uiFilters.billingSearch)}" style="max-width:340px;" />
          <div class="chip-row" style="margin:0;">
            ${['ALL', 'PAID', 'PARTIAL', 'UNPAID'].map(f => `
              <button type="button" class="chip ${uiFilters.billingFilter === f ? 'active' : ''}" data-bill-filter="${f}">${f}</button>
            `).join('')}
          </div>
        </div>
      </div>

      <div class="list-stack">
        ${list.length === 0 ? `<div class="card" style="text-align:center; color:var(--ink-muted); padding:32px;">${esc(t('noRecords'))}</div>` : list.map(inv => {
          const pillCls = inv.paymentStatus === 'PAID' ? 'pill-emerald' : inv.paymentStatus === 'PARTIAL' ? 'pill-amber' : 'pill-crimson';
          return `
            <div class="record-card">
              <div class="space-between">
                <div>
                  <span class="pill pill-gold mono">${esc(inv.invoiceNumber)}</span>
                  <strong style="margin-left:8px; font-size:16px;">${esc(inv.customerName || 'Walk-in Customer')}</strong>
                  <span style="color:var(--ink-muted); font-size:13px; margin-left:6px;">${esc(inv.customerPhone)}</span>
                </div>
                <span class="pill ${pillCls}">${esc(inv.paymentStatus)} · ${esc(inv.paymentMode)}</span>
              </div>
              <div style="font-size:12.5px; color:var(--ink-muted); margin-top:6px;">
                ${formatDate(inv.invoiceDateEpochMs)} · ${(inv.lineItems || []).map(l => `${esc(l.itemName)} (${esc(l.purityLabel)} ${formatGrams(l.netWeightGrams)})`).join(', ')}
              </div>
              <div class="metrics-4">
                <div><div class="m-lbl">Subtotal</div><div class="m-val mono">${formatInr(inv.subtotal)}</div></div>
                <div><div class="m-lbl">GST (${num(inv.gstPercent)}%)</div><div class="m-val mono">${formatInr(inv.gstAmount)}</div></div>
                <div><div class="m-lbl">Grand Total</div><div class="m-val mono" style="color:var(--maroon);">${formatInr(inv.grandTotal)}</div></div>
                <div><div class="m-lbl">Balance Due</div><div class="m-val mono" style="color:${num(inv.balanceDue) > 0 ? 'var(--crimson)' : 'var(--emerald)'};">${formatInr(inv.balanceDue)}</div></div>
              </div>
              <div class="row">
                ${num(inv.balanceDue) > 0 ? `<button type="button" class="btn btn-emerald btn-sm" data-collect-bill="${esc(inv.id)}">₹ Collect Balance</button>` : ''}
                <button type="button" class="btn btn-outline btn-sm" data-print-bill="${esc(inv.id)}">🖨 ${esc(t('print'))}</button>
                <button type="button" class="btn btn-danger btn-sm" data-del-bill="${esc(inv.id)}">${esc(t('delete'))}</button>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    document.getElementById('btnNewInvoice').addEventListener('click', openNewInvoiceModal);
    document.getElementById('inpBillSearch').addEventListener('input', e => { uiFilters.billingSearch = e.target.value; renderBilling(root); });
    document.querySelectorAll('[data-bill-filter]').forEach(b => b.addEventListener('click', () => {
      uiFilters.billingFilter = b.getAttribute('data-bill-filter');
      renderBilling(root);
    }));
    document.querySelectorAll('[data-collect-bill]').forEach(b => b.addEventListener('click', () => openCollectBillModal(b.getAttribute('data-collect-bill'))));
    document.querySelectorAll('[data-print-bill]').forEach(b => b.addEventListener('click', () => printInvoice(b.getAttribute('data-print-bill'))));
    document.querySelectorAll('[data-del-bill]').forEach(b => b.addEventListener('click', async () => {
      if (!confirm('Delete this invoice? (Any linked stock will be restored to IN_STOCK)')) return;
      const id = b.getAttribute('data-del-bill');
      const target = state.invoices.find(x => x.id === id);
      if (target && Array.isArray(target.lineItems)) {
        target.lineItems.forEach(li => {
          if (!li.inventoryItemId) return;
          const stock = state.inventory.find(x => x.id === li.inventoryItemId);
          if (stock) {
            stock.quantity = num(stock.quantity, 0) + 1;
            if (stock.quantity > 0) stock.status = 'IN_STOCK';
          }
        });
      }
      state.invoices = state.invoices.filter(x => x.id !== id);
      await persistState();
      showToast('Invoice deleted & stock restored.');
      renderAll();
    }));
  }

  function openNewInvoiceModal() {
    const s = state.settings;
    const invNum = `${s.invoicePrefix || 'AJ'}-${s.nextInvoiceNumber || 1001}`;
    const inStock = state.inventory.filter(i => i.status === 'IN_STOCK' && num(i.quantity, 1) > 0);
    let lineItems = [];

    const renderModal = () => {
      const subtotal = lineItems.reduce((a, l) => a + num(l.lineTotal), 0);
      const gstPct = num(document.getElementById('billGstPct')?.value, s.defaultGstPercent);
      const disc = num(document.getElementById('billDiscount')?.value, 0);
      const oldGold = num(document.getElementById('billOldGold')?.value, 0);
      const gstAmt = (subtotal * gstPct) / 100.0;
      const grandTotal = Math.max(0, subtotal + gstAmt - disc - oldGold);
      const paidEl = document.getElementById('billPaid');
      if (paidEl && paidEl.dataset.touched !== '1') paidEl.value = Math.round(grandTotal);
      const summaryEl = document.getElementById('billLiveSummary');
      if (summaryEl) {
        summaryEl.innerHTML = `Subtotal: <strong>${formatInr(subtotal)}</strong> · GST: <strong>${formatInr(gstAmt)}</strong> · Grand Total: <strong style="color:var(--maroon); font-size:17px;">${formatInr(grandTotal)}</strong>`;
      }
      const listEl = document.getElementById('billLinesList');
      if (listEl) {
        listEl.innerHTML = lineItems.length === 0
          ? `<div style="font-size:12.5px; color:var(--ink-muted); padding:8px 0;">Add at least one jewellery item below.</div>`
          : lineItems.map((li, idx) => `
              <div class="space-between" style="padding:8px 10px; background:var(--surface-alt); border-radius:10px; margin-bottom:6px; font-size:13px;">
                <div>
                  <strong>${esc(li.itemName)}</strong> (${esc(li.purityLabel)} · ${formatGrams(li.netWeightGrams)} · Rate ${formatInr(li.ratePerGram)}/g)
                  ${li.inventoryItemId ? `<span class="pill pill-emerald" style="margin-left:6px; font-size:10.5px;">Stock Linked</span>` : ''}
                </div>
                <div class="row">
                  <strong class="mono">${formatInr(li.lineTotal)}</strong>
                  <button type="button" class="btn btn-danger btn-sm" data-rm-line="${idx}">✕</button>
                </div>
              </div>
            `).join('');
        listEl.querySelectorAll('[data-rm-line]').forEach(btn => btn.addEventListener('click', () => {
          lineItems.splice(Number(btn.getAttribute('data-rm-line')), 1);
          renderModal();
        }));
      }
    };

    showModal(`
      <div class="space-between" style="margin-bottom:12px;">
        <h2 style="color:var(--maroon);">New GST Invoice · <span class="mono">${esc(invNum)}</span></h2>
        <button type="button" class="btn btn-outline btn-sm" id="closeModalBtn">✕</button>
      </div>

      <div class="grid-2">
        <label class="field">Pick Saved Customer (Optional)
          <select id="billPickCust">
            <option value="">-- Enter Manually --</option>
            ${state.customers.map(c => `<option value="${esc(c.id)}">${esc(c.name)} (${esc(c.phone)})</option>`).join('')}
          </select>
        </label>
        <label class="field">Customer Name *
          <input type="text" id="billCustName" placeholder="e.g. Rajesh Verma" />
        </label>
      </div>
      <div class="grid-2">
        <label class="field">Phone Number
          <input type="tel" id="billCustPhone" placeholder="10-digit mobile" />
        </label>
        <label class="field">Customer GSTIN / PAN (Optional)
          <input type="text" id="billCustGstin" />
        </label>
      </div>

      <div class="card" style="padding:12px; background:var(--surface);">
        <h3 style="font-size:14px;">Add Ornament Line Item</h3>
        ${inStock.length ? `
          <label class="field">Quick Pick from In-Stock Inventory (Auto-deducts stock)
            <select id="billPickStock">
              <option value="">-- Custom / Unlisted Item --</option>
              ${inStock.map(i => `<option value="${esc(i.id)}">${esc(i.name)} · ${esc(i.purityLabel)} · ${formatGrams(i.netWeightGrams)} [Qty: ${num(i.quantity, 1)}] (SKU ${esc(i.sku)})</option>`).join('')}
            </select>
          </label>
        ` : ''}
        <div class="grid-3">
          <label class="field">Item Name *<input type="text" id="liName" placeholder="22K Gold Chain" /></label>
          <label class="field">Metal
            <select id="liMetal"><option value="GOLD">GOLD</option><option value="SILVER">SILVER</option></select>
          </label>
          <label class="field">Purity
            <select id="liPurity">
              <option value="22K">22K</option><option value="24K">24K</option><option value="20K">20K</option>
              <option value="18K">18K</option><option value="14K">14K</option><option value="999">999 Silver</option><option value="925">925 Silver</option>
            </select>
          </label>
        </div>
        <div class="grid-3">
          <label class="field">Gross Wt (g)<input type="number" step="0.01" id="liGross" value="10" /></label>
          <label class="field">Net Wt (g) *<input type="number" step="0.01" id="liNet" value="10" /></label>
          <label class="field">HUID (Optional)<input type="text" id="liHuid" placeholder="6-char HUID" /></label>
        </div>
        <div class="grid-3">
          <label class="field">Making %<input type="number" step="0.1" id="liMakingPct" value="${num(s.defaultMakingPercent, 10)}" /></label>
          <label class="field">Stone Charge (₹)<input type="number" step="1" id="liStone" value="0" /></label>
          <div style="display:flex; align-items:flex-end; padding-bottom:10px;">
            <button type="button" class="btn btn-gold btn-full" id="btnAddLineItem">+ Add Item</button>
          </div>
        </div>
        <div id="billLinesList"></div>
      </div>

      <div class="grid-3">
        <label class="field">GST %<input type="number" step="0.1" id="billGstPct" value="${num(s.defaultGstPercent, 3)}" /></label>
        <label class="field">Discount (₹)<input type="number" step="1" id="billDiscount" value="0" /></label>
        <label class="field">Old Gold Exchange (₹)<input type="number" step="1" id="billOldGold" value="0" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Amount Paid Now (₹)<input type="number" step="1" id="billPaid" value="0" /></label>
        <label class="field">Payment Mode
          <select id="billPayMode">
            <option value="CASH">CASH</option><option value="UPI">UPI</option><option value="CARD">CARD</option><option value="BANK">BANK TRANSFER</option>
          </select>
        </label>
      </div>

      <div id="billLiveSummary" class="card" style="background:var(--gold-soft); border-color:var(--gold-bright); padding:12px; font-size:14px;"></div>

      <div class="row" style="justify-content:flex-end;">
        <button type="button" class="btn btn-outline" id="cancelBillBtn">${esc(t('cancel'))}</button>
        <button type="button" class="btn btn-primary" id="saveBillBtn">✓ Save GST Invoice</button>
      </div>
    `);

    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('cancelBillBtn').addEventListener('click', closeModal);

    document.getElementById('billPickCust').addEventListener('change', e => {
      const c = state.customers.find(x => x.id === e.target.value);
      if (c) {
        document.getElementById('billCustName').value = c.name;
        document.getElementById('billCustPhone').value = c.phone;
        document.getElementById('billCustGstin').value = c.gstinOrPan;
      }
    });

    const stockSel = document.getElementById('billPickStock');
    if (stockSel) {
      stockSel.addEventListener('change', e => {
        const it = state.inventory.find(x => x.id === e.target.value);
        if (it) {
          document.getElementById('liName').value = it.name;
          document.getElementById('liMetal').value = it.metalType;
          document.getElementById('liPurity').value = it.purityLabel;
          document.getElementById('liGross').value = it.grossWeightGrams;
          document.getElementById('liNet').value = it.netWeightGrams;
          document.getElementById('liHuid').value = it.huid;
          document.getElementById('liStone').value = it.stoneCharge;
          if (it.makingChargeType === 'PERCENT') document.getElementById('liMakingPct').value = it.makingChargeValue;
        }
      });
    }

    document.getElementById('btnAddLineItem').addEventListener('click', () => {
      const itemName = document.getElementById('liName').value.trim();
      const metalType = document.getElementById('liMetal').value;
      const purityLabel = document.getElementById('liPurity').value;
      const grossWeightGrams = num(document.getElementById('liGross').value);
      const netWeightGrams = num(document.getElementById('liNet').value);
      const huid = document.getElementById('liHuid').value.trim();
      const makingPct = num(document.getElementById('liMakingPct').value);
      const stoneCharge = num(document.getElementById('liStone').value);
      let inventoryItemId = stockSel ? stockSel.value : '';

      if (!itemName || netWeightGrams <= 0) return showToast('Enter item name and positive net weight.');

      // Smart Auto-Match with In-Stock Inventory even if user typed name or HUID manually
      if (!inventoryItemId) {
        const matchedStock = state.inventory.find(st =>
          st.status === 'IN_STOCK' && num(st.quantity, 1) > 0 && (
            (huid && st.huid && st.huid.toLowerCase() === huid.toLowerCase()) ||
            (st.name.trim().toLowerCase() === itemName.toLowerCase() && st.purityLabel === purityLabel)
          )
        );
        if (matchedStock) {
          inventoryItemId = matchedStock.id;
        }
      }

      const rpg = ratePerGram(state.settings, metalType, purityLabel);
      const metalCost = netWeightGrams * rpg;
      const makingChargeAmount = metalCost * (makingPct / 100.0);
      const lineTotal = metalCost + makingChargeAmount + stoneCharge;

      lineItems.push({
        itemName, huid, metalType, purityLabel,
        grossWeightGrams: grossWeightGrams || netWeightGrams,
        netWeightGrams, ratePerGram: rpg, makingChargeAmount, stoneCharge, lineTotal, inventoryItemId
      });
      document.getElementById('liName').value = '';
      document.getElementById('liHuid').value = '';
      if (stockSel) stockSel.value = '';
      renderModal();
    });

    ['billGstPct', 'billDiscount', 'billOldGold'].forEach(id => {
      document.getElementById(id).addEventListener('input', renderModal);
    });
    document.getElementById('billPaid').addEventListener('input', e => { e.target.dataset.touched = '1'; });

    document.getElementById('saveBillBtn').addEventListener('click', async () => {
      if (lineItems.length === 0) return showToast('Please add at least one item to the invoice.');
      const customerName = document.getElementById('billCustName').value.trim() || 'Walk-in Customer';
      const customerPhone = document.getElementById('billCustPhone').value.trim();
      const customerGstin = document.getElementById('billCustGstin').value.trim();
      let customerId = document.getElementById('billPickCust').value;

      if (!customerId && customerName !== 'Walk-in Customer') {
        const existing = state.customers.find(c => c.name.toLowerCase() === customerName.toLowerCase() && (!customerPhone || c.phone === customerPhone));
        if (existing) customerId = existing.id;
        else {
          const newC = { id: uid(), name: customerName, phone: customerPhone, address: '', gstinOrPan: customerGstin, notes: '', openingBalance: 0 };
          state.customers.push(newC);
          customerId = newC.id;
        }
      }

      const subtotal = lineItems.reduce((a, l) => a + num(l.lineTotal), 0);
      const gstPercent = num(document.getElementById('billGstPct').value, 3);
      const discountAmount = num(document.getElementById('billDiscount').value, 0);
      const oldGoldDeduction = num(document.getElementById('billOldGold').value, 0);
      const gstAmount = (subtotal * gstPercent) / 100.0;
      const grandTotal = Math.max(0, subtotal + gstAmount - discountAmount - oldGoldDeduction);
      const amountPaid = Math.max(0, num(document.getElementById('billPaid').value, grandTotal));
      const balanceDue = Math.max(0, grandTotal - amountPaid);
      const paymentStatus = balanceDue <= 1 ? 'PAID' : amountPaid > 0 ? 'PARTIAL' : 'UNPAID';

      const inv = {
        id: uid(),
        invoiceNumber: invNum,
        customerId, customerName, customerPhone, customerGstin,
        invoiceDateEpochMs: Date.now(),
        lineItems, subtotal, gstPercent, gstAmount, discountAmount, oldGoldDeduction,
        grandTotal, amountPaid, balanceDue,
        paymentMode: document.getElementById('billPayMode').value,
        paymentStatus,
        notes: ''
      };
      state.invoices.push(inv);
      state.settings.nextInvoiceNumber = num(state.settings.nextInvoiceNumber, 1001) + 1;

      // Auto-deduct stock (Quantity & Weight)
      let deductedCount = 0;
      lineItems.forEach(li => {
        if (!li.inventoryItemId) return;
        const stock = state.inventory.find(x => x.id === li.inventoryItemId);
        if (stock) {
          deductedCount++;
          stock.quantity = Math.max(0, num(stock.quantity, 1) - 1);
          if (stock.quantity <= 0) {
            stock.status = 'SOLD';
          }
        }
      });

      await persistState();
      closeModal();
      showToast(deductedCount > 0 ? `Invoice ${invNum} saved & ${deductedCount} stock item(s) deducted!` : `Invoice ${invNum} saved!`);
      renderAll();
    });

    renderModal();
  }

  function openCollectBillModal(invId) {
    const inv = state.invoices.find(x => x.id === invId);
    if (!inv) return;
    showModal(`
      <h2 style="color:var(--maroon); margin-bottom:10px;">Collect Balance · ${esc(inv.invoiceNumber)}</h2>
      <p style="font-size:13px; color:var(--ink-muted); margin-bottom:12px;">Customer: <strong>${esc(inv.customerName)}</strong> · Balance Due: <strong class="mono">${formatInr(inv.balanceDue)}</strong></p>
      <label class="field">Amount Received (₹)
        <input type="number" id="colAmt" value="${Math.round(num(inv.balanceDue))}" />
      </label>
      <div class="row" style="justify-content:flex-end;">
        <button type="button" class="btn btn-outline" id="closeModalBtn">${esc(t('cancel'))}</button>
        <button type="button" class="btn btn-emerald" id="confirmCollectBtn">✓ Record Payment</button>
      </div>
    `);
    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('confirmCollectBtn').addEventListener('click', async () => {
      const amt = num(document.getElementById('colAmt').value, 0);
      if (amt <= 0) return showToast('Enter positive amount.');
      inv.amountPaid = num(inv.amountPaid) + amt;
      inv.balanceDue = Math.max(0, num(inv.grandTotal) - inv.amountPaid);
      inv.paymentStatus = inv.balanceDue <= 1 ? 'PAID' : 'PARTIAL';
      await persistState();
      closeModal();
      showToast('Payment recorded!');
      renderAll();
    });
  }

  function printInvoice(invId) {
    const inv = state.invoices.find(x => x.id === invId);
    if (!inv) return;
    const s = state.settings;
    const w = window.open('', '_blank', 'width=820,height=900');
    if (!w) return showToast('Allow popups to print invoice.');
    w.document.write(`<!DOCTYPE html><html><head><title>${esc(inv.invoiceNumber)}</title>
      <style>
        body{font-family:'Segoe UI',sans-serif;padding:28px;color:#22171A;}
        .hdr{border-bottom:2px solid #5B1325;padding-bottom:12px;margin-bottom:16px;display:flex;justify-content:space-between;}
        h1{margin:0;color:#5B1325;font-family:Georgia,serif;}
        table{width:100%;border-collapse:collapse;margin:14px 0;}
        th,td{border:1px solid #d7c7b5;padding:8px 10px;text-align:left;font-size:13px;}
        th{background:#F7E9ED;color:#5B1325;}
        .r{text-align:right;font-family:Consolas,monospace;}
        .tot{max-width:320px;margin-left:auto;margin-top:12px;}
        .tot div{display:flex;justify-content:space-between;padding:4px 0;font-size:14px;}
      </style></head><body>
      <div class="hdr">
        <div>
          <h1>${esc(s.shopName)}</h1>
          <div>${esc(s.tagline)}</div>
          <div style="font-size:12px;">${esc(s.address)} ${s.phone ? '• ' + esc(s.phone) : ''}</div>
          ${s.gstin ? `<div style="font-size:12px;"><strong>GSTIN:</strong> ${esc(s.gstin)}</div>` : ''}
        </div>
        <div style="text-align:right;">
          <div style="font-weight:700;color:#5B1325;font-size:18px;">TAX INVOICE</div>
          <div><strong>Bill #:</strong> ${esc(inv.invoiceNumber)}</div>
          <div><strong>Date:</strong> ${esc(formatDate(inv.invoiceDateEpochMs))}</div>
        </div>
      </div>
      <div style="margin-bottom:14px;">
        <strong>Billed To:</strong> ${esc(inv.customerName)} ${inv.customerPhone ? '(' + esc(inv.customerPhone) + ')' : ''}
        ${inv.customerGstin ? ` • GSTIN/PAN: ${esc(inv.customerGstin)}` : ''}
      </div>
      <table>
        <thead><tr><th>#</th><th>Description / HUID</th><th>Purity</th><th class="r">Net Wt</th><th class="r">Rate/g</th><th class="r">Making</th><th class="r">Stone</th><th class="r">Amount</th></tr></thead>
        <tbody>
          ${(inv.lineItems || []).map((l, i) => `
            <tr>
              <td>${i + 1}</td>
              <td>${esc(l.itemName)}${l.huid ? ` <small>[HUID: ${esc(l.huid)}]</small>` : ''}</td>
              <td>${esc(l.purityLabel)}</td>
              <td class="r">${formatGrams(l.netWeightGrams)}</td>
              <td class="r">${formatInr(l.ratePerGram)}</td>
              <td class="r">${formatInr(l.makingChargeAmount)}</td>
              <td class="r">${formatInr(l.stoneCharge)}</td>
              <td class="r"><strong>${formatInr(l.lineTotal)}</strong></td>
            </tr>
          `).join('')}
        </tbody>
      </table>
      <div class="tot">
        <div><span>Subtotal</span><span>${formatInr(inv.subtotal)}</span></div>
        <div><span>GST (${num(inv.gstPercent)}%)</span><span>${formatInr(inv.gstAmount)}</span></div>
        ${num(inv.discountAmount) > 0 ? `<div><span>Discount</span><span>-${formatInr(inv.discountAmount)}</span></div>` : ''}
        ${num(inv.oldGoldDeduction) > 0 ? `<div><span>Old Gold Exchange</span><span>-${formatInr(inv.oldGoldDeduction)}</span></div>` : ''}
        <div style="border-top:2px solid #5B1325;font-weight:700;font-size:16px;padding-top:8px;"><span>Grand Total</span><span>${formatInr(inv.grandTotal)}</span></div>
        <div><span>Paid (${esc(inv.paymentMode)})</span><span>${formatInr(inv.amountPaid)}</span></div>
        <div><span>Balance Due</span><span>${formatInr(inv.balanceDue)}</span></div>
      </div>
      <p style="margin-top:36px;font-size:12px;color:#6A5A5E;">${esc(s.posterFooterNote)} · Generated offline via SwarnaDesk</p>
      <script>window.onload=()=>window.print();</script></body></html>`);
    w.document.close();
  }

  // -------------------------------------------------------------------------
  // 3. DEDICATED GIRVI MODULE (WITH WEBCAM/IMPORT PHOTO & FINGERPRINT)
  // -------------------------------------------------------------------------
  function renderGirvi(root) {
    const q = uiFilters.girviSearch.toLowerCase();
    const activeLoans = state.girviLoans.filter(g => g.status === 'ACTIVE');
    const totalOutPrincipal = activeLoans.reduce((a, g) => a + computeGirviSnapshot(g).outstandingPrincipal, 0);
    const totalDueInterest = activeLoans.reduce((a, g) => a + computeGirviSnapshot(g).interestDue, 0);
    const overdueCount = activeLoans.filter(g => computeGirviSnapshot(g).isOverdue).length;

    const list = state.girviLoans
      .slice()
      .sort((a, b) => num(b.startDateEpochMs) - num(a.startDateEpochMs))
      .filter(g => {
        const snap = computeGirviSnapshot(g);
        if (uiFilters.girviFilter === 'ACTIVE' && g.status !== 'ACTIVE') return false;
        if (uiFilters.girviFilter === 'OVERDUE' && !snap.isOverdue) return false;
        if (uiFilters.girviFilter === 'REDEEMED' && g.status !== 'REDEEMED') return false;
        if (!q) return true;
        return (g.ticketNumber || '').toLowerCase().includes(q)
          || (g.customerName || '').toLowerCase().includes(q)
          || (g.customerPhone || '').toLowerCase().includes(q)
          || (g.itemDescription || '').toLowerCase().includes(q)
          || (g.packetNumber || '').toLowerCase().includes(q);
      });

    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(t('navGirvi'))} Ledger (Mortgage)</h1>
          <p>${activeLoans.length} active loans · Live interest, Customer Photo, Fingerprint &amp; LTV</p>
        </div>
        <button type="button" class="btn btn-primary" id="btnNewGirvi">${esc(t('newGirvi'))}</button>
      </div>

      <div class="kpi-grid">
        <div class="kpi-card" style="background:var(--gold-soft);">
          <div class="k-lbl">Outstanding Principal</div>
          <div class="k-val mono" style="color:var(--gold);">${formatInr(totalOutPrincipal)}</div>
          <div class="k-sub">${activeLoans.length} active packets</div>
        </div>
        <div class="kpi-card" style="background:var(--emerald-soft);">
          <div class="k-lbl">Accrued Interest Due</div>
          <div class="k-val mono" style="color:var(--emerald);">${formatInr(totalDueInterest)}</div>
          <div class="k-sub">Live as of today</div>
        </div>
        <div class="kpi-card" style="background:${overdueCount > 0 ? 'var(--crimson-soft)' : 'var(--surface)'};">
          <div class="k-lbl">Overdue Loans</div>
          <div class="k-val mono" style="color:${overdueCount > 0 ? 'var(--crimson)' : 'var(--ink)'};">${overdueCount}</div>
          <div class="k-sub">Past due date</div>
        </div>
      </div>

      <div class="card">
        <div class="space-between">
          <input type="search" id="inpGirviSearch" placeholder="${esc(t('searchPlaceholder'))}" value="${esc(uiFilters.girviSearch)}" style="max-width:340px;" />
          <div class="chip-row" style="margin:0;">
            ${[
              ['ACTIVE', t('active')], ['OVERDUE', t('overdue')], ['REDEEMED', t('redeemed')], ['ALL', t('all')]
            ].map(([f, lbl]) => `
              <button type="button" class="chip ${uiFilters.girviFilter === f ? 'active' : ''}" data-girvi-filter="${f}">${esc(lbl)}</button>
            `).join('')}
          </div>
        </div>
      </div>

      <div class="list-stack">
        ${list.length === 0 ? `<div class="card" style="text-align:center; color:var(--ink-muted); padding:32px;">${esc(t('noRecords'))}</div>` : list.map(g => {
          const snap = computeGirviSnapshot(g);
          const badge = g.status === 'REDEEMED'
            ? `<span class="pill pill-emerald">REDEEMED</span>`
            : snap.isOverdue
              ? `<span class="pill pill-crimson">OVERDUE</span>`
              : `<span class="pill pill-gold">ACTIVE · ${snap.daysElapsed}d</span>`;
          return `
            <div class="record-card ${snap.isOverdue ? 'overdue' : ''}">
              <div class="space-between">
                <div class="row">
                  ${g.photoUri ? `<img src="${esc(g.photoUri)}" alt="Customer" style="width:44px;height:44px;border-radius:10px;object-fit:cover;border:1.5px solid var(--gold-bright);" />` : ''}
                  <div>
                    <span class="pill pill-gold mono">${esc(g.ticketNumber)}</span>
                    ${g.packetNumber ? `<span class="pill" style="background:var(--surface-alt); margin-left:4px;">Pkt ${esc(g.packetNumber)}</span>` : ''}
                    <strong style="margin-left:8px; font-size:16px;">${esc(g.customerName)}</strong>
                    <span style="color:var(--ink-muted); font-size:13px; margin-left:6px;">${esc(g.customerPhone)}</span>
                    ${g.fingerprintUri ? `<span class="pill pill-emerald" style="margin-left:6px; font-size:10.5px;">✓ Thumb Verified</span>` : ''}
                  </div>
                </div>
                ${badge}
              </div>
              <div style="font-size:13px; color:var(--ink-muted); margin-top:6px;">
                <strong>${esc(g.itemDescription)}</strong> · ${esc(g.metalType)} ${esc(g.purityLabel)} · Net ${formatGrams(g.netWeightGrams)} (Gross ${formatGrams(g.grossWeightGrams)}) · ${num(g.monthlyInterestRate)}%/mo (${esc(g.interestMode)})
              </div>
              <div class="metrics-4">
                <div><div class="m-lbl">Principal Bal.</div><div class="m-val mono">${formatInr(snap.outstandingPrincipal)}</div></div>
                <div><div class="m-lbl">Interest Due</div><div class="m-val mono" style="color:var(--amber);">${formatInr(snap.interestDue)}</div></div>
                <div><div class="m-lbl">Total Payable</div><div class="m-val mono" style="color:var(--maroon);">${formatInr(snap.totalPayable)}</div></div>
                <div><div class="m-lbl">Collateral / LTV</div><div class="m-val mono">${formatInr(snap.estCollateralValue)} (${Math.round(snap.ltvPercent)}%)</div></div>
              </div>
              <div class="row">
                <button type="button" class="btn btn-primary btn-sm" data-girvi-detail="${esc(g.id)}">📋 Ledger, Photo &amp; History (${(g.repaymentHistory || []).length})</button>
                ${g.status === 'ACTIVE' ? `<button type="button" class="btn btn-emerald btn-sm" data-girvi-pay="${esc(g.id)}">₹ Log Repayment</button>` : ''}
                <button type="button" class="btn btn-outline btn-sm" data-girvi-print="${esc(g.id)}">🖨 Slip</button>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    document.getElementById('btnNewGirvi').addEventListener('click', openNewGirviModal);
    document.getElementById('inpGirviSearch').addEventListener('input', e => { uiFilters.girviSearch = e.target.value; renderGirvi(root); });
    document.querySelectorAll('[data-girvi-filter]').forEach(b => b.addEventListener('click', () => {
      uiFilters.girviFilter = b.getAttribute('data-girvi-filter');
      renderGirvi(root);
    }));
    document.querySelectorAll('[data-girvi-detail]').forEach(b => b.addEventListener('click', () => openGirviDetailModal(b.getAttribute('data-girvi-detail'))));
    document.querySelectorAll('[data-girvi-pay]').forEach(b => b.addEventListener('click', () => openGirviRepayModal(b.getAttribute('data-girvi-pay'))));
    document.querySelectorAll('[data-girvi-print]').forEach(b => b.addEventListener('click', () => printGirviSlip(b.getAttribute('data-girvi-print'))));
  }

  function stopWebcam() {
    if (activeWebcamStream) {
      activeWebcamStream.getTracks().forEach(tr => tr.stop());
      activeWebcamStream = null;
    }
  }

  function openNewGirviModal() {
    const ticket = 'GRV-' + (1001 + state.girviLoans.length);
    let capturedPhotoUri = '';
    let capturedFingerprintUri = '';

    showModal(`
      <div class="space-between" style="margin-bottom:10px;">
        <h2 style="color:var(--maroon);">New Girvi Loan · <span class="mono">${esc(ticket)}</span></h2>
        <button type="button" class="btn btn-outline btn-sm" id="closeModalBtn">✕</button>
      </div>

      <!-- Customer Photo & Fingerprint Capture Section -->
      <div class="card" style="background:var(--surface); padding:12px; margin-bottom:12px;">
        <h3 style="font-size:14px; margin-bottom:8px;">📸 Customer Photo &amp; 👆 Fingerprint Verification</h3>
        <div class="grid-2">
          <div style="border:1px dashed #d7c7b5; border-radius:10px; padding:10px; text-align:center;">
            <div style="font-size:12px; font-weight:700; margin-bottom:6px;">Customer Photo</div>
            <video id="gWebcamVideo" autoplay playsinline style="display:none; width:100%; max-height:150px; border-radius:8px; background:#000; margin-bottom:6px;"></video>
            <img id="gPhotoPreview" alt="Customer" style="display:none; width:110px; height:110px; object-fit:cover; border-radius:10px; margin:0 auto 6px; border:2px solid var(--gold-bright);" />
            <div class="row" style="justify-content:center;">
              <button type="button" class="btn btn-gold btn-sm" id="btnStartWebcam">📷 Webcam</button>
              <button type="button" class="btn btn-emerald btn-sm" id="btnSnapWebcam" style="display:none;">✓ Capture</button>
              <button type="button" class="btn btn-outline btn-sm" id="btnImportPhoto">📁 Import</button>
            </div>
            <input type="file" id="gPhotoFileInp" accept="image/*" style="display:none;" />
          </div>

          <div style="border:1px dashed #d7c7b5; border-radius:10px; padding:10px; text-align:center;">
            <div style="font-size:12px; font-weight:700; margin-bottom:6px;">Thumb / Fingerprint Scan</div>
            <img id="gThumbPreview" alt="Fingerprint" style="display:none; width:110px; height:110px; object-fit:contain; background:#fff; border-radius:10px; margin:0 auto 6px; border:2px solid var(--emerald);" />
            <div class="row" style="justify-content:center;">
              <button type="button" class="btn btn-outline btn-sm" id="btnImportThumb">👆 Upload / Scan Thumb</button>
              <button type="button" class="btn btn-gold btn-sm" id="btnDrawThumb">✍ Digital Pad</button>
            </div>
            <canvas id="gThumbPad" width="180" height="90" style="display:none; border:1px solid #ccc; background:#fff; border-radius:8px; margin:6px auto 0; touch-action:none;"></canvas>
            <button type="button" class="btn btn-emerald btn-sm" id="btnSavePadThumb" style="display:none; margin-top:4px;">✓ Save Pad Mark</button>
            <input type="file" id="gThumbFileInp" accept="image/*" style="display:none;" />
          </div>
        </div>
      </div>

      <div class="grid-2">
        <label class="field">Pick Saved Customer
          <select id="gPickCust">
            <option value="">-- Enter Manually --</option>
            ${state.customers.map(c => `<option value="${esc(c.id)}">${esc(c.name)} (${esc(c.phone)})</option>`).join('')}
          </select>
        </label>
        <label class="field">Customer Name *<input type="text" id="gCustName" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Phone Number *<input type="tel" id="gCustPhone" /></label>
        <label class="field">Address / Village<input type="text" id="gCustAddr" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Pledged Item Description *<input type="text" id="gItemDesc" placeholder="e.g. 22K Gold Mangalsutra + 2 Bangles" /></label>
        <label class="field">Locker / Packet #<input type="text" id="gPacket" placeholder="e.g. A-14" /></label>
      </div>
      <div class="grid-3">
        <label class="field">Metal<select id="gMetal"><option value="GOLD">GOLD</option><option value="SILVER">SILVER</option></select></label>
        <label class="field">Purity<select id="gPurity"><option value="22K">22K</option><option value="24K">24K</option><option value="20K">20K</option><option value="18K">18K</option><option value="999">999 Silver</option><option value="925">925 Silver</option></select></label>
        <label class="field">Due Period (Days)<input type="number" id="gDueDays" value="90" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Gross Weight (g)<input type="number" step="0.01" id="gGrossWt" value="15" /></label>
        <label class="field">Net Weight (g) *<input type="number" step="0.01" id="gNetWt" value="14.5" /></label>
      </div>
      <div class="grid-3">
        <label class="field">Loan Principal (₹) *<input type="number" id="gPrincipal" value="50000" /></label>
        <label class="field">Interest % / Month *<input type="number" step="0.1" id="gRate" value="2.0" /></label>
        <label class="field">Interest Mode<select id="gMode"><option value="SIMPLE">Simple</option><option value="COMPOUND">Monthly Compound</option></select></label>
      </div>
      <label class="field">Notes<input type="text" id="gNotes" placeholder="Witness, ID proof, special terms..." /></label>
      <div id="gLivePreview" class="card" style="background:var(--gold-soft); border-color:var(--gold-bright); padding:10px; font-size:13px;"></div>
      <div class="row" style="justify-content:flex-end;">
        <button type="button" class="btn btn-outline" id="cancelGModal">${esc(t('cancel'))}</button>
        <button type="button" class="btn btn-primary" id="saveGirviBtn">✓ Create Girvi Ticket</button>
      </div>
    `);

    // Webcam & Photo Import Handlers
    const videoEl = document.getElementById('gWebcamVideo');
    const snapBtn = document.getElementById('btnSnapWebcam');
    const photoPrev = document.getElementById('gPhotoPreview');

    document.getElementById('btnStartWebcam').addEventListener('click', async () => {
      try {
        stopWebcam();
        activeWebcamStream = await navigator.mediaDevices.getUserMedia({ video: true });
        videoEl.srcObject = activeWebcamStream;
        videoEl.style.display = 'block';
        snapBtn.style.display = 'inline-flex';
      } catch (_) {
        showToast('Webcam access unavailable. Use Import button to pick photo.');
      }
    });

    snapBtn.addEventListener('click', async () => {
      if (!videoEl.videoWidth) return;
      const c = document.createElement('canvas');
      c.width = videoEl.videoWidth;
      c.height = videoEl.videoHeight;
      c.getContext('2d').drawImage(videoEl, 0, 0);
      capturedPhotoUri = await compressImageDataUrl(c.toDataURL('image/jpeg', 0.85), 380, 0.72);
      stopWebcam();
      videoEl.style.display = 'none';
      snapBtn.style.display = 'none';
      photoPrev.src = capturedPhotoUri;
      photoPrev.style.display = 'block';
      showToast('Customer photo captured!');
    });

    document.getElementById('btnImportPhoto').addEventListener('click', () => document.getElementById('gPhotoFileInp').click());
    document.getElementById('gPhotoFileInp').addEventListener('change', async (e) => {
      const f = e.target.files && e.target.files[0];
      if (!f) return;
      capturedPhotoUri = await readFileAsCompressedDataUrl(f, 380);
      stopWebcam();
      videoEl.style.display = 'none';
      snapBtn.style.display = 'none';
      photoPrev.src = capturedPhotoUri;
      photoPrev.style.display = 'block';
      showToast('Customer photo imported!');
    });

    // Fingerprint Upload & Digital Touch/Mouse Pad Handlers
    const thumbPrev = document.getElementById('gThumbPreview');
    document.getElementById('btnImportThumb').addEventListener('click', () => document.getElementById('gThumbFileInp').click());
    document.getElementById('gThumbFileInp').addEventListener('change', async (e) => {
      const f = e.target.files && e.target.files[0];
      if (!f) return;
      capturedFingerprintUri = await readFileAsCompressedDataUrl(f, 320);
      thumbPrev.src = capturedFingerprintUri;
      thumbPrev.style.display = 'block';
      showToast('Fingerprint image attached!');
    });

    const pad = document.getElementById('gThumbPad');
    const savePadBtn = document.getElementById('btnSavePadThumb');
    let drawing = false;
    document.getElementById('btnDrawThumb').addEventListener('click', () => {
      pad.style.display = 'block';
      savePadBtn.style.display = 'inline-flex';
      const ctx = pad.getContext('2d');
      ctx.fillStyle = '#ffffff';
      ctx.fillRect(0, 0, pad.width, pad.height);
      ctx.strokeStyle = '#1b1b6f';
      ctx.lineWidth = 2.5;
    });
    const getPos = (ev) => {
      const rect = pad.getBoundingClientRect();
      const clientX = ev.touches ? ev.touches[0].clientX : ev.clientX;
      const clientY = ev.touches ? ev.touches[0].clientY : ev.clientY;
      return { x: clientX - rect.left, y: clientY - rect.top };
    };
    pad.addEventListener('pointerdown', (e) => { drawing = true; const p = getPos(e); const ctx = pad.getContext('2d'); ctx.beginPath(); ctx.moveTo(p.x, p.y); });
    pad.addEventListener('pointermove', (e) => { if (!drawing) return; const p = getPos(e); const ctx = pad.getContext('2d'); ctx.lineTo(p.x, p.y); ctx.stroke(); });
    pad.addEventListener('pointerup', () => { drawing = false; });
    savePadBtn.addEventListener('click', () => {
      capturedFingerprintUri = pad.toDataURL('image/png');
      pad.style.display = 'none';
      savePadBtn.style.display = 'none';
      thumbPrev.src = capturedFingerprintUri;
      thumbPrev.style.display = 'block';
      showToast('Digital signature / thumb mark saved!');
    });

    const updatePreview = () => {
      const m = document.getElementById('gMetal').value;
      const p = document.getElementById('gPurity').value;
      const net = num(document.getElementById('gNetWt').value);
      const prin = num(document.getElementById('gPrincipal').value);
      const rate = num(document.getElementById('gRate').value);
      const val = net * ratePerGram(state.settings, m, p);
      const ltv = val > 0 ? Math.round((prin / val) * 100) : 0;
      const moInt = prin * (rate / 100.0);
      document.getElementById('gLivePreview').innerHTML =
        `Est. Market Collateral: <strong class="mono">${formatInr(val)}</strong> · LTV Ratio: <strong style="color:${ltv > 80 ? 'var(--crimson)' : 'var(--emerald)'};">${ltv}%</strong> · Monthly Interest: <strong class="mono">${formatInr(moInt)}/mo</strong>`;
    };
    ['gMetal', 'gPurity', 'gNetWt', 'gPrincipal', 'gRate'].forEach(id => document.getElementById(id).addEventListener('input', updatePreview));
    updatePreview();

    document.getElementById('gPickCust').addEventListener('change', e => {
      const c = state.customers.find(x => x.id === e.target.value);
      if (c) {
        document.getElementById('gCustName').value = c.name;
        document.getElementById('gCustPhone').value = c.phone;
        document.getElementById('gCustAddr').value = c.address;
      }
    });

    const handleClose = () => { stopWebcam(); closeModal(); };
    document.getElementById('closeModalBtn').addEventListener('click', handleClose);
    document.getElementById('cancelGModal').addEventListener('click', handleClose);
    document.getElementById('saveGirviBtn').addEventListener('click', async () => {
      const customerName = document.getElementById('gCustName').value.trim();
      const itemDescription = document.getElementById('gItemDesc').value.trim();
      const principalAmount = num(document.getElementById('gPrincipal').value);
      const netWeightGrams = num(document.getElementById('gNetWt').value);
      if (!customerName || !itemDescription || principalAmount <= 0 || netWeightGrams <= 0) {
        return showToast('Fill customer name, item description, net weight, and loan amount.');
      }
      const customerPhone = document.getElementById('gCustPhone').value.trim();
      const customerAddress = document.getElementById('gCustAddr').value.trim();
      let customerId = document.getElementById('gPickCust').value;
      if (!customerId) {
        const existing = state.customers.find(c => c.name.toLowerCase() === customerName.toLowerCase());
        if (existing) customerId = existing.id;
        else {
          const newC = { id: uid(), name: customerName, phone: customerPhone, address: customerAddress, gstinOrPan: '', notes: '', openingBalance: 0 };
          state.customers.push(newC);
          customerId = newC.id;
        }
      }
      const now = Date.now();
      const dueDays = Math.max(1, num(document.getElementById('gDueDays').value, 90));
      state.girviLoans.push({
        id: uid(),
        ticketNumber: ticket,
        customerId, customerName, customerPhone, customerAddress,
        itemDescription,
        packetNumber: document.getElementById('gPacket').value.trim(),
        metalType: document.getElementById('gMetal').value,
        purityLabel: document.getElementById('gPurity').value,
        grossWeightGrams: num(document.getElementById('gGrossWt').value) || netWeightGrams,
        netWeightGrams,
        principalAmount,
        monthlyInterestRate: num(document.getElementById('gRate').value, 2.0),
        interestMode: document.getElementById('gMode').value,
        startDateEpochMs: now,
        dueDateEpochMs: now + dueDays * 86400000,
        totalInterestPaid: 0,
        principalRepaid: 0,
        repaymentHistory: [],
        status: 'ACTIVE',
        redeemedDateEpochMs: 0,
        photoUri: capturedPhotoUri,
        fingerprintUri: capturedFingerprintUri,
        notes: document.getElementById('gNotes').value.trim()
      });
      await persistState();
      stopWebcam();
      closeModal();
      showToast(`Girvi Ticket ${ticket} saved!`);
      renderAll();
    });
  }

  function openGirviDetailModal(id) {
    const g = state.girviLoans.find(x => x.id === id);
    if (!g) return;
    const snap = computeGirviSnapshot(g);
    const hist = (g.repaymentHistory || []).slice().sort((a, b) => num(b.paidAtEpochMs) - num(a.paidAtEpochMs));

    showModal(`
      <div class="space-between" style="margin-bottom:10px;">
        <div>
          <span class="pill pill-gold mono">${esc(g.ticketNumber)}</span>
          <strong style="margin-left:8px; font-size:18px; color:var(--maroon);">${esc(g.customerName)}</strong>
        </div>
        <button type="button" class="btn btn-outline btn-sm" id="closeModalBtn">✕</button>
      </div>

      ${(g.photoUri || g.fingerprintUri) ? `
        <div class="row" style="margin-bottom:12px; gap:14px; background:var(--surface); padding:10px; border-radius:10px;">
          ${g.photoUri ? `<div><div style="font-size:11px; color:var(--ink-muted); margin-bottom:4px;">Customer Photo</div><img src="${esc(g.photoUri)}" alt="Customer" style="width:96px; height:96px; object-fit:cover; border-radius:10px; border:2px solid var(--gold-bright);" /></div>` : ''}
          ${g.fingerprintUri ? `<div><div style="font-size:11px; color:var(--ink-muted); margin-bottom:4px;">Fingerprint / Sign</div><img src="${esc(g.fingerprintUri)}" alt="Fingerprint" style="width:96px; height:96px; object-fit:contain; background:#fff; border-radius:10px; border:2px solid var(--emerald);" /></div>` : ''}
        </div>
      ` : ''}

      <div style="font-size:13px; color:var(--ink-muted); margin-bottom:12px;">
        ${esc(g.customerPhone)} ${g.customerAddress ? '• ' + esc(g.customerAddress) : ''}<br/>
        <strong>Item:</strong> ${esc(g.itemDescription)} (${esc(g.metalType)} ${esc(g.purityLabel)}, Net ${formatGrams(g.netWeightGrams)}, Gross ${formatGrams(g.grossWeightGrams)})
        ${g.packetNumber ? ` · Packet #${esc(g.packetNumber)}` : ''}<br/>
        <strong>Start:</strong> ${formatDate(g.startDateEpochMs)} · <strong>Due:</strong> ${formatDate(g.dueDateEpochMs)} · <strong>Rate:</strong> ${num(g.monthlyInterestRate)}%/mo (${esc(g.interestMode)})
      </div>

      <div class="metrics-4">
        <div><div class="m-lbl">Original Loan</div><div class="m-val mono">${formatInr(g.principalAmount)}</div></div>
        <div><div class="m-lbl">Principal Bal.</div><div class="m-val mono">${formatInr(snap.outstandingPrincipal)}</div></div>
        <div><div class="m-lbl">Interest Due</div><div class="m-val mono" style="color:var(--amber);">${formatInr(snap.interestDue)}</div></div>
        <div><div class="m-lbl">Total Payoff</div><div class="m-val mono" style="color:var(--maroon);">${formatInr(snap.totalPayable)}</div></div>
      </div>

      ${g.status === 'ACTIVE' ? `
        <div class="card" style="background:var(--gold-soft); border-color:var(--gold-bright); padding:12px;">
          <div class="space-between" style="margin-bottom:6px;">
            <strong style="font-size:13px;">Future Redemption Estimator</strong>
            <span class="mono" id="estDaysLbl" style="font-size:12.5px; font-weight:700;">Today (+0 days)</span>
          </div>
          <input type="range" id="estDaysSlider" min="0" max="180" value="0" />
          <div id="estPayoffOut" style="font-size:13.5px; margin-top:6px;"></div>
        </div>
      ` : ''}

      <h3 style="margin:12px 0 8px; color:var(--maroon); font-size:15px;">Repayment History Log (${hist.length})</h3>
      ${hist.length === 0
        ? `<div style="font-size:13px; color:var(--ink-muted); padding:8px 0;">No repayments logged yet.</div>`
        : hist.map(h => `
            <div class="timeline-item">
              <div class="space-between">
                <strong>${esc(h.type.replace(/_/g, ' '))} · ${esc(h.paymentMode)}</strong>
                <span style="font-size:12px; color:var(--ink-muted);">${formatDate(h.paidAtEpochMs)}</span>
              </div>
              <div class="mono" style="font-size:13px; margin-top:2px;">
                Interest: ${formatInr(h.interestPaid)} · Principal: ${formatInr(h.principalPaid)} · Total: <strong>${formatInr(num(h.interestPaid) + num(h.principalPaid))}</strong>
              </div>
              ${h.note ? `<div style="font-size:12px; color:var(--ink-muted); margin-top:2px;">${esc(h.note)}</div>` : ''}
            </div>
          `).join('')}

      <div class="row" style="justify-content:space-between; margin-top:14px;">
        <button type="button" class="btn btn-danger btn-sm" id="btnDelGirvi">${esc(t('delete'))}</button>
        <div class="row">
          <button type="button" class="btn btn-outline btn-sm" id="btnPrintGirviModal">🖨 Print Slip</button>
          ${g.status === 'ACTIVE' ? `
            <button type="button" class="btn btn-gold btn-sm" id="btnPartialPayModal">₹ Partial Payment</button>
            <button type="button" class="btn btn-emerald btn-sm" id="btnRedeemModal">✓ Full Redemption</button>
          ` : ''}
        </div>
      </div>
    `);

    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('btnPrintGirviModal').addEventListener('click', () => printGirviSlip(g.id));
    document.getElementById('btnDelGirvi').addEventListener('click', async () => {
      if (!confirm('Delete this Girvi record permanently?')) return;
      state.girviLoans = state.girviLoans.filter(x => x.id !== g.id);
      await persistState();
      closeModal();
      showToast('Girvi record deleted.');
      renderAll();
    });

    const slider = document.getElementById('estDaysSlider');
    if (slider) {
      const updateSlider = () => {
        const extra = num(slider.value);
        const futureMs = Date.now() + extra * 86400000;
        const fSnap = computeGirviSnapshot(g, futureMs);
        document.getElementById('estDaysLbl').textContent = extra === 0 ? 'Today (+0 days)' : `+${extra} days (${formatDate(futureMs)})`;
        document.getElementById('estPayoffOut').innerHTML = `Projected Interest: <strong class="mono">${formatInr(fSnap.interestDue)}</strong> · Total Redemption: <strong class="mono" style="color:var(--maroon);">${formatInr(fSnap.totalPayable)}</strong>`;
      };
      slider.addEventListener('input', updateSlider);
      updateSlider();
    }

    const partBtn = document.getElementById('btnPartialPayModal');
    if (partBtn) partBtn.addEventListener('click', () => openGirviRepayModal(g.id, false));
    const redBtn = document.getElementById('btnRedeemModal');
    if (redBtn) redBtn.addEventListener('click', () => openGirviRepayModal(g.id, true));
  }

  function openGirviRepayModal(id, isFullRedeem = false) {
    const g = state.girviLoans.find(x => x.id === id);
    if (!g) return;
    const snap = computeGirviSnapshot(g);
    showModal(`
      <h2 style="color:var(--maroon); margin-bottom:8px;">${isFullRedeem ? 'Full Girvi Redemption' : 'Log Girvi Repayment'} · ${esc(g.ticketNumber)}</h2>
      <p style="font-size:13px; color:var(--ink-muted); margin-bottom:12px;">
        ${esc(g.customerName)} · Outstanding Principal: <strong class="mono">${formatInr(snap.outstandingPrincipal)}</strong> · Interest Due: <strong class="mono">${formatInr(snap.interestDue)}</strong>
      </p>
      <div class="grid-2">
        <label class="field">Interest Paid (₹)
          <input type="number" id="rpInt" value="${Math.round(snap.interestDue)}" />
        </label>
        <label class="field">Principal Paid (₹)
          <input type="number" id="rpPrin" value="${isFullRedeem ? Math.round(snap.outstandingPrincipal) : 0}" />
        </label>
      </div>
      <div class="grid-2">
        <label class="field">Payment Mode
          <select id="rpMode"><option value="CASH">CASH</option><option value="UPI">UPI</option><option value="BANK">BANK</option></select>
        </label>
        <label class="field">Note / Receipt #
          <input type="text" id="rpNote" placeholder="${isFullRedeem ? 'Full settlement & ornament returned' : 'Monthly interest / part principal'}" />
        </label>
      </div>
      <div class="row" style="justify-content:flex-end;">
        <button type="button" class="btn btn-outline" id="closeModalBtn">${esc(t('cancel'))}</button>
        <button type="button" class="btn btn-emerald" id="saveRpBtn">✓ ${isFullRedeem ? 'Confirm Redemption' : 'Save Repayment'}</button>
      </div>
    `);
    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('saveRpBtn').addEventListener('click', async () => {
      const interestPaid = Math.max(0, num(document.getElementById('rpInt').value));
      const principalPaid = Math.max(0, num(document.getElementById('rpPrin').value));
      if (interestPaid <= 0 && principalPaid <= 0) return showToast('Enter interest or principal amount.');

      g.totalInterestPaid = num(g.totalInterestPaid) + interestPaid;
      g.principalRepaid = Math.min(num(g.principalAmount), num(g.principalRepaid) + principalPaid);
      if (!Array.isArray(g.repaymentHistory)) g.repaymentHistory = [];
      const fullyClosed = isFullRedeem || g.principalRepaid >= num(g.principalAmount) - 1;
      g.repaymentHistory.push({
        paidAtEpochMs: Date.now(),
        type: fullyClosed ? 'FULL_REDEMPTION' : (principalPaid > 0 ? 'PARTIAL_REPAYMENT' : 'INTEREST_PAYMENT'),
        interestPaid,
        principalPaid,
        paymentMode: document.getElementById('rpMode').value,
        note: document.getElementById('rpNote').value.trim()
      });
      if (fullyClosed) {
        g.status = 'REDEEMED';
        g.redeemedDateEpochMs = Date.now();
      }
      await persistState();
      closeModal();
      showToast(fullyClosed ? `Ticket ${g.ticketNumber} marked REDEEMED!` : 'Repayment logged in history!');
      renderAll();
    });
  }

  function printGirviSlip(id) {
    const g = state.girviLoans.find(x => x.id === id);
    if (!g) return;
    const s = state.settings;
    const snap = computeGirviSnapshot(g);
    const w = window.open('', '_blank', 'width=760,height=850');
    if (!w) return showToast('Allow popups to print slip.');
    w.document.write(`<!DOCTYPE html><html><head><title>${esc(g.ticketNumber)}</title>
      <style>
        body{font-family:'Segoe UI',sans-serif;padding:28px;color:#22171A;}
        h1{margin:0;color:#5B1325;font-family:Georgia,serif;}
        .box{border:1px solid #d7c7b5;border-radius:10px;padding:14px;margin:12px 0;}
        table{width:100%;border-collapse:collapse;margin-top:10px;}
        th,td{border:1px solid #d7c7b5;padding:7px 9px;font-size:13px;text-align:left;}
        th{background:#F7E9ED;color:#5B1325;}
      </style></head><body>
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <div>
          <h1>${esc(s.shopName)} — GIRVI RECEIPT</h1>
          <div>${esc(s.address)} ${s.phone ? '• ' + esc(s.phone) : ''}</div>
        </div>
        ${g.photoUri ? `<img src="${esc(g.photoUri)}" style="width:82px;height:82px;object-fit:cover;border-radius:8px;border:1px solid #5B1325;" />` : ''}
      </div>
      <div class="box">
        <strong>Ticket #:</strong> ${esc(g.ticketNumber)} ${g.packetNumber ? `· <strong>Packet #:</strong> ${esc(g.packetNumber)}` : ''} · <strong>Status:</strong> ${esc(g.status)}<br/>
        <strong>Customer:</strong> ${esc(g.customerName)} (${esc(g.customerPhone)}) ${g.customerAddress ? '— ' + esc(g.customerAddress) : ''}<br/>
        <strong>Start Date:</strong> ${formatDate(g.startDateEpochMs)} · <strong>Due Date:</strong> ${formatDate(g.dueDateEpochMs)}
      </div>
      <div class="box">
        <strong>Pledged Ornament:</strong> ${esc(g.itemDescription)}<br/>
        <strong>Metal / Purity:</strong> ${esc(g.metalType)} ${esc(g.purityLabel)} · <strong>Gross Wt:</strong> ${formatGrams(g.grossWeightGrams)} · <strong>Net Wt:</strong> ${formatGrams(g.netWeightGrams)}<br/>
        <strong>Loan Principal:</strong> ${formatInr(g.principalAmount)} · <strong>Interest Rate:</strong> ${num(g.monthlyInterestRate)}% / month (${esc(g.interestMode)})<br/>
        <strong>Current Principal Balance:</strong> ${formatInr(snap.outstandingPrincipal)} · <strong>Interest Due Today:</strong> ${formatInr(snap.interestDue)} · <strong>Total Payoff:</strong> ${formatInr(snap.totalPayable)}
      </div>
      ${(g.repaymentHistory || []).length ? `
        <h3>Repayment History</h3>
        <table><thead><tr><th>Date</th><th>Type</th><th>Interest</th><th>Principal</th><th>Mode</th><th>Note</th></tr></thead>
        <tbody>${g.repaymentHistory.map(h => `<tr><td>${formatDate(h.paidAtEpochMs)}</td><td>${esc(h.type)}</td><td>${formatInr(h.interestPaid)}</td><td>${formatInr(h.principalPaid)}</td><td>${esc(h.paymentMode)}</td><td>${esc(h.note)}</td></tr>`).join('')}</tbody></table>
      ` : ''}
      <div style="margin-top:44px;display:flex;justify-content:space-between;align-items:flex-end;">
        <div>
          ${g.fingerprintUri ? `<img src="${esc(g.fingerprintUri)}" style="width:74px;height:74px;object-fit:contain;display:block;margin-bottom:4px;border:1px solid #ccc;" />` : ''}
          _______________________<br/>Customer Thumb / Signature
        </div>
        <div>_______________________<br/>Authorised Signatory</div>
      </div>
      <script>window.onload=()=>window.print();</script></body></html>`);
    w.document.close();
  }

  // -------------------------------------------------------------------------
  // 4. INVENTORY STOCK REGISTER
  // -------------------------------------------------------------------------
  function renderInventory(root) {
    const q = uiFilters.inventorySearch.toLowerCase();
    const inStock = state.inventory.filter(i => i.status === 'IN_STOCK' && num(i.quantity, 1) > 0);
    const goldWt = inStock.filter(i => i.metalType === 'GOLD').reduce((a, i) => a + num(i.netWeightGrams) * Math.max(1, num(i.quantity, 1)), 0);
    const silverWt = inStock.filter(i => i.metalType === 'SILVER').reduce((a, i) => a + num(i.netWeightGrams) * Math.max(1, num(i.quantity, 1)), 0);
    const totalVal = inStock.reduce((a, i) => a + computeStockValue(i), 0);

    const list = state.inventory.filter(i => {
      if (uiFilters.inventoryFilter !== 'ALL' && i.status !== uiFilters.inventoryFilter) return false;
      if (!q) return true;
      return (i.name || '').toLowerCase().includes(q)
        || (i.sku || '').toLowerCase().includes(q)
        || (i.huid || '').toLowerCase().includes(q)
        || (i.category || '').toLowerCase().includes(q);
    });

    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(t('navInventory'))} Register</h1>
          <p>${inStock.length} ornaments in stock · Live market valuation</p>
        </div>
        <button type="button" class="btn btn-primary" id="btnAddStock">${esc(t('addStock'))}</button>
      </div>

      <div class="kpi-grid">
        <div class="kpi-card" style="background:var(--gold-soft);"><div class="k-lbl">Gold Stock Weight</div><div class="k-val mono" style="color:var(--gold);">${formatGrams(goldWt)}</div></div>
        <div class="kpi-card" style="background:var(--surface);"><div class="k-lbl">Silver Stock Weight</div><div class="k-val mono">${formatGrams(silverWt)}</div></div>
        <div class="kpi-card" style="background:var(--emerald-soft);"><div class="k-lbl">Estimated Stock Value</div><div class="k-val mono" style="color:var(--emerald);">${formatInr(totalVal)}</div></div>
      </div>

      <div class="card">
        <div class="space-between">
          <input type="search" id="inpInvSearch" placeholder="Search SKU, HUID, ornament..." value="${esc(uiFilters.inventorySearch)}" style="max-width:340px;" />
          <div class="chip-row" style="margin:0;">
            ${[['IN_STOCK', t('inStock')], ['SOLD', t('sold')], ['ALL', t('all')]].map(([f, lbl]) => `
              <button type="button" class="chip ${uiFilters.inventoryFilter === f ? 'active' : ''}" data-inv-filter="${f}">${esc(lbl)}</button>
            `).join('')}
          </div>
        </div>
      </div>

      <div class="list-stack">
        ${list.length === 0 ? `<div class="card" style="text-align:center; color:var(--ink-muted); padding:32px;">${esc(t('noRecords'))}</div>` : list.map(i => `
          <div class="record-card">
            <div class="space-between">
              <div>
                <span class="pill pill-gold mono">${esc(i.sku || 'SKU')}</span>
                <strong style="margin-left:8px; font-size:16px;">${esc(i.name)}</strong>
                ${i.huid ? `<span class="pill" style="background:var(--surface-alt); margin-left:6px;">HUID: ${esc(i.huid)}</span>` : ''}
              </div>
              <span class="pill ${i.status === 'IN_STOCK' ? 'pill-emerald' : 'pill-crimson'}">${esc(i.status)} · Qty ${num(i.quantity, 0)}</span>
            </div>
            <div class="metrics-4">
              <div><div class="m-lbl">Metal / Purity</div><div class="m-val">${esc(i.metalType)} ${esc(i.purityLabel)}</div></div>
              <div><div class="m-lbl">Gross / Net Wt</div><div class="m-val mono">${formatGrams(i.grossWeightGrams)} / ${formatGrams(i.netWeightGrams)}</div></div>
              <div><div class="m-lbl">Making</div><div class="m-val mono">${num(i.makingChargeValue)}${i.makingChargeType === 'PERCENT' ? '%' : '₹'}</div></div>
              <div><div class="m-lbl">Live Est. Value</div><div class="m-val mono" style="color:var(--maroon);">${formatInr(computeStockValue(i))}</div></div>
            </div>
            <div class="row">
              <button type="button" class="btn btn-outline btn-sm" data-edit-stock="${esc(i.id)}">✎ Edit</button>
              <button type="button" class="btn btn-danger btn-sm" data-del-stock="${esc(i.id)}">${esc(t('delete'))}</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;

    document.getElementById('btnAddStock').addEventListener('click', () => openStockModal(null));
    document.getElementById('inpInvSearch').addEventListener('input', e => { uiFilters.inventorySearch = e.target.value; renderInventory(root); });
    document.querySelectorAll('[data-inv-filter]').forEach(b => b.addEventListener('click', () => {
      uiFilters.inventoryFilter = b.getAttribute('data-inv-filter');
      renderInventory(root);
    }));
    document.querySelectorAll('[data-edit-stock]').forEach(b => b.addEventListener('click', () => openStockModal(b.getAttribute('data-edit-stock'))));
    document.querySelectorAll('[data-del-stock]').forEach(b => b.addEventListener('click', async () => {
      if (!confirm('Delete this ornament?')) return;
      const id = b.getAttribute('data-del-stock');
      state.inventory = state.inventory.filter(x => x.id !== id);
      await persistState();
      showToast('Ornament deleted.');
      renderAll();
    }));
  }

  function openStockModal(editId) {
    const existing = editId ? state.inventory.find(x => x.id === editId) : null;
    const item = existing || {
      sku: 'JW-' + (101 + state.inventory.length), huid: '', name: '', category: 'Ring',
      metalType: 'GOLD', purityLabel: '22K', grossWeightGrams: 5, stoneWeightGrams: 0, netWeightGrams: 5,
      makingChargeType: 'PERCENT', makingChargeValue: state.settings.defaultMakingPercent || 10,
      stoneCharge: 0, quantity: 1, status: 'IN_STOCK'
    };
    showModal(`
      <h2 style="color:var(--maroon); margin-bottom:10px;">${existing ? 'Edit Ornament' : 'Add Ornament to Stock'}</h2>
      <div class="grid-2">
        <label class="field">Ornament Name *<input type="text" id="stName" value="${esc(item.name)}" placeholder="22K Bridal Necklace" /></label>
        <label class="field">Category<input type="text" id="stCat" value="${esc(item.category)}" placeholder="Ring, Chain, Bangle..." /></label>
      </div>
      <div class="grid-3">
        <label class="field">SKU / Tag #<input type="text" id="stSku" value="${esc(item.sku)}" /></label>
        <label class="field">BIS HUID<input type="text" id="stHuid" value="${esc(item.huid)}" /></label>
        <label class="field">Quantity<input type="number" id="stQty" value="${num(item.quantity, 1)}" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Metal<select id="stMetal"><option value="GOLD" ${item.metalType === 'GOLD' ? 'selected' : ''}>GOLD</option><option value="SILVER" ${item.metalType === 'SILVER' ? 'selected' : ''}>SILVER</option></select></label>
        <label class="field">Purity<select id="stPurity">${['24K', '22K', '20K', '18K', '14K', '999', '925'].map(p => `<option value="${p}" ${item.purityLabel === p ? 'selected' : ''}>${p}</option>`).join('')}</select></label>
      </div>
      <div class="grid-3">
        <label class="field">Gross Wt (g)<input type="number" step="0.01" id="stGross" value="${num(item.grossWeightGrams)}" /></label>
        <label class="field">Stone Wt (g)<input type="number" step="0.01" id="stStoneWt" value="${num(item.stoneWeightGrams)}" /></label>
        <label class="field">Net Wt (g) *<input type="number" step="0.01" id="stNet" value="${num(item.netWeightGrams)}" /></label>
      </div>
      <div class="grid-3">
        <label class="field">Making Type<select id="stMakeType"><option value="PERCENT" ${item.makingChargeType === 'PERCENT' ? 'selected' : ''}>Percent (%)</option><option value="PER_GRAM" ${item.makingChargeType === 'PER_GRAM' ? 'selected' : ''}>Per Gram (₹/g)</option><option value="FIXED" ${item.makingChargeType === 'FIXED' ? 'selected' : ''}>Fixed (₹)</option></select></label>
        <label class="field">Making Value<input type="number" step="0.1" id="stMakeVal" value="${num(item.makingChargeValue)}" /></label>
        <label class="field">Stone Charge (₹)<input type="number" id="stStoneChg" value="${num(item.stoneCharge)}" /></label>
      </div>
      <div class="row" style="justify-content:flex-end;">
        <button type="button" class="btn btn-outline" id="closeModalBtn">${esc(t('cancel'))}</button>
        <button type="button" class="btn btn-primary" id="saveStockBtn">✓ ${esc(t('save'))}</button>
      </div>
    `);
    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('saveStockBtn').addEventListener('click', async () => {
      const name = document.getElementById('stName').value.trim();
      const net = num(document.getElementById('stNet').value);
      if (!name || net <= 0) return showToast('Enter ornament name and positive net weight.');
      const qty = Math.max(0, num(document.getElementById('stQty').value, 1));
      const data = {
        id: existing ? existing.id : uid(),
        sku: document.getElementById('stSku').value.trim(),
        huid: document.getElementById('stHuid').value.trim(),
        name,
        category: document.getElementById('stCat').value.trim() || 'Jewellery',
        metalType: document.getElementById('stMetal').value,
        purityLabel: document.getElementById('stPurity').value,
        grossWeightGrams: num(document.getElementById('stGross').value) || net,
        stoneWeightGrams: num(document.getElementById('stStoneWt').value),
        netWeightGrams: net,
        makingChargeType: document.getElementById('stMakeType').value,
        makingChargeValue: num(document.getElementById('stMakeVal').value),
        stoneCharge: num(document.getElementById('stStoneChg').value),
        quantity: qty,
        status: qty > 0 ? 'IN_STOCK' : 'SOLD',
        photoUri: existing ? existing.photoUri : ''
      };
      if (existing) Object.assign(existing, data);
      else state.inventory.push(data);
      await persistState();
      closeModal();
      showToast('Inventory saved!');
      renderAll();
    });
  }

  // -------------------------------------------------------------------------
  // 5. CUSTOMERS KHATA & FULL PURCHASE/GIRVI HISTORY PROFILE
  // -------------------------------------------------------------------------
  function getCustomerRelatedRecords(c) {
    const cBills = state.invoices
      .filter(i => i.customerId === c.id || (c.phone && i.customerPhone === c.phone) || (!i.customerId && (i.customerName || '').trim().toLowerCase() === (c.name || '').trim().toLowerCase()))
      .sort((a, b) => num(b.invoiceDateEpochMs) - num(a.invoiceDateEpochMs));

    const cGirvi = state.girviLoans
      .filter(g => g.customerId === c.id || (c.phone && g.customerPhone === c.phone) || (!g.customerId && (g.customerName || '').trim().toLowerCase() === (c.name || '').trim().toLowerCase()))
      .sort((a, b) => num(b.startDateEpochMs) - num(a.startDateEpochMs));

    const bought = cBills.reduce((a, i) => a + num(i.grandTotal), 0);
    const billsDue = cBills.reduce((a, i) => a + Math.max(0, num(i.balanceDue)), 0);
    const udhaar = Math.max(0, num(c.openingBalance) + billsDue);
    return { cBills, cGirvi, bought, billsDue, udhaar };
  }

  function renderCustomers(root) {
    const q = uiFilters.customerSearch.toLowerCase();
    const list = state.customers.filter(c => {
      if (!q) return true;
      return (c.name || '').toLowerCase().includes(q)
        || (c.phone || '').toLowerCase().includes(q)
        || (c.address || '').toLowerCase().includes(q);
    });

    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(t('navCustomers'))} Khata</h1>
          <p>${state.customers.length} customers saved offline · Click any customer for full purchase &amp; Girvi history</p>
        </div>
        <button type="button" class="btn btn-primary" id="btnAddCust">${esc(t('addCustomer'))}</button>
      </div>

      <div class="card">
        <input type="search" id="inpCustSearch" placeholder="Search customer name, phone, village..." value="${esc(uiFilters.customerSearch)}" style="max-width:360px;" />
      </div>

      <div class="list-stack">
        ${list.length === 0 ? `<div class="card" style="text-align:center; color:var(--ink-muted); padding:32px;">${esc(t('noRecords'))}</div>` : list.map(c => {
          const { cBills, cGirvi, bought, udhaar } = getCustomerRelatedRecords(c);
          const activeGirviCount = cGirvi.filter(g => g.status === 'ACTIVE').length;
          return `
            <div class="record-card">
              <div class="space-between">
                <div>
                  <strong style="font-size:16px; cursor:pointer; color:var(--maroon); text-decoration:underline;" data-view-cust="${esc(c.id)}">${esc(c.name)}</strong>
                  <span style="color:var(--ink-muted); font-size:13px; margin-left:8px;">${esc(c.phone)}</span>
                </div>
                <div class="row">
                  <span class="pill pill-emerald">Bought ${formatInr(bought)} (${cBills.length})</span>
                  ${udhaar > 0 ? `<span class="pill pill-crimson">Udhaar ${formatInr(udhaar)}</span>` : ''}
                  ${activeGirviCount ? `<span class="pill pill-gold">${activeGirviCount} Active Girvi</span>` : ''}
                </div>
              </div>
              <div style="font-size:12.5px; color:var(--ink-muted); margin:6px 0 10px;">
                ${esc([c.address, c.gstinOrPan ? 'GST/PAN: ' + c.gstinOrPan : '', c.notes].filter(Boolean).join(' • '))}
              </div>
              <div class="row">
                <button type="button" class="btn btn-primary btn-sm" data-view-cust="${esc(c.id)}">📋 Full Profile &amp; History (${cBills.length + cGirvi.length})</button>
                <button type="button" class="btn btn-outline btn-sm" data-edit-cust="${esc(c.id)}">✎ Edit</button>
                <button type="button" class="btn btn-danger btn-sm" data-del-cust="${esc(c.id)}">${esc(t('delete'))}</button>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    document.getElementById('btnAddCust').addEventListener('click', () => openCustomerModal(null));
    document.getElementById('inpCustSearch').addEventListener('input', e => { uiFilters.customerSearch = e.target.value; renderCustomers(root); });
    document.querySelectorAll('[data-view-cust]').forEach(b => b.addEventListener('click', () => openCustomerProfileModal(b.getAttribute('data-view-cust'))));
    document.querySelectorAll('[data-edit-cust]').forEach(b => b.addEventListener('click', () => openCustomerModal(b.getAttribute('data-edit-cust'))));
    document.querySelectorAll('[data-del-cust]').forEach(b => b.addEventListener('click', async () => {
      if (!confirm('Delete this customer profile?')) return;
      const id = b.getAttribute('data-del-cust');
      state.customers = state.customers.filter(x => x.id !== id);
      await persistState();
      showToast('Customer deleted.');
      renderAll();
    }));
  }

  function openCustomerProfileModal(custId) {
    const c = state.customers.find(x => x.id === custId);
    if (!c) return;
    const { cBills, cGirvi, bought, udhaar } = getCustomerRelatedRecords(c);

    showModal(`
      <div class="space-between" style="margin-bottom:10px;">
        <div>
          <h2 style="color:var(--maroon); margin:0;">${esc(c.name)}</h2>
          <div style="font-size:13px; color:var(--ink-muted);">
            ${esc(c.phone || 'No phone')} ${c.address ? '• ' + esc(c.address) : ''} ${c.gstinOrPan ? '• GST/PAN: ' + esc(c.gstinOrPan) : ''}
          </div>
        </div>
        <button type="button" class="btn btn-outline btn-sm" id="closeModalBtn">✕</button>
      </div>

      <div class="metrics-4" style="margin-bottom:14px;">
        <div><div class="m-lbl">Total Purchased</div><div class="m-val mono" style="color:var(--emerald);">${formatInr(bought)}</div></div>
        <div><div class="m-lbl">Total Bills</div><div class="m-val mono">${cBills.length}</div></div>
        <div><div class="m-lbl">Pending Udhaar</div><div class="m-val mono" style="color:${udhaar > 0 ? 'var(--crimson)' : 'var(--emerald)'};">${formatInr(udhaar)}</div></div>
        <div><div class="m-lbl">Girvi Records</div><div class="m-val mono">${cGirvi.length}</div></div>
      </div>

      ${udhaar > 0 ? `
        <div class="card" style="background:var(--amber-soft); border-color:var(--amber); padding:10px 12px; margin-bottom:14px;">
          <div class="space-between">
            <span style="font-size:13px;">Pending Udhaar Balance: <strong class="mono" style="color:var(--crimson);">${formatInr(udhaar)}</strong></span>
            <div class="row">
              <input type="number" id="custPayUdhaarInp" value="${Math.round(udhaar)}" style="width:120px; padding:6px 8px;" />
              <button type="button" class="btn btn-emerald btn-sm" id="btnReceiveCustUdhaar">✓ Receive Udhaar</button>
            </div>
          </div>
        </div>
      ` : ''}

      <h3 style="color:var(--maroon); font-size:15px; margin:10px 0 8px;">🧾 Purchase &amp; Jewellery History (${cBills.length})</h3>
      ${cBills.length === 0
        ? `<div style="font-size:13px; color:var(--ink-muted); padding:8px 0;">No purchases recorded for this customer yet.</div>`
        : cBills.map(inv => `
            <div class="timeline-item" style="margin-bottom:8px;">
              <div class="space-between">
                <div>
                  <span class="pill pill-gold mono">${esc(inv.invoiceNumber)}</span>
                  <strong style="margin-left:6px;">${formatDate(inv.invoiceDateEpochMs)}</strong>
                </div>
                <div class="row">
                  <strong class="mono" style="color:var(--maroon);">${formatInr(inv.grandTotal)}</strong>
                  ${num(inv.balanceDue) > 0 ? `<span class="pill pill-crimson">Due ${formatInr(inv.balanceDue)}</span>` : `<span class="pill pill-emerald">PAID</span>`}
                  <button type="button" class="btn btn-outline btn-sm" data-prof-print-bill="${esc(inv.id)}">🖨</button>
                </div>
              </div>
              <div style="font-size:12.5px; color:var(--ink); margin-top:6px;">
                ${(inv.lineItems || []).map(l => `
                  <div style="padding:2px 0;">• <strong>${esc(l.itemName)}</strong> (${esc(l.purityLabel)}) — Net Wt: <span class="mono">${formatGrams(l.netWeightGrams)}</span> @ ${formatInr(l.ratePerGram)}/g = <strong class="mono">${formatInr(l.lineTotal)}</strong></div>
                `).join('')}
              </div>
            </div>
          `).join('')}

      <h3 style="color:var(--maroon); font-size:15px; margin:14px 0 8px;">🔐 Girvi / Mortgage History (${cGirvi.length})</h3>
      ${cGirvi.length === 0
        ? `<div style="font-size:13px; color:var(--ink-muted); padding:8px 0;">No Girvi loans recorded for this customer.</div>`
        : cGirvi.map(g => {
            const snap = computeGirviSnapshot(g);
            return `
              <div class="timeline-item" style="margin-bottom:8px;">
                <div class="space-between">
                  <div>
                    <span class="pill pill-gold mono">${esc(g.ticketNumber)}</span>
                    <strong style="margin-left:6px;">${esc(g.itemDescription)}</strong> (${esc(g.purityLabel)} · ${formatGrams(g.netWeightGrams)})
                  </div>
                  <span class="pill ${g.status === 'REDEEMED' ? 'pill-emerald' : 'pill-amber'}">${esc(g.status)} · ${formatInr(g.principalAmount)}</span>
                </div>
                <div style="font-size:12px; color:var(--ink-muted); margin-top:4px;">
                  Start: ${formatDate(g.startDateEpochMs)} · Payoff: <strong class="mono">${formatInr(snap.totalPayable)}</strong>
                </div>
              </div>
            `;
          }).join('')}

      <div class="row" style="justify-content:flex-end; margin-top:14px;">
        <button type="button" class="btn btn-outline btn-sm" id="btnEditFromProfile">✎ Edit Profile</button>
        <button type="button" class="btn btn-primary btn-sm" id="closeModalBtn2">${esc(t('close'))}</button>
      </div>
    `);

    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('closeModalBtn2').addEventListener('click', closeModal);
    document.getElementById('btnEditFromProfile').addEventListener('click', () => openCustomerModal(c.id));
    document.querySelectorAll('[data-prof-print-bill]').forEach(b => b.addEventListener('click', () => printInvoice(b.getAttribute('data-prof-print-bill'))));

    const recBtn = document.getElementById('btnReceiveCustUdhaar');
    if (recBtn) {
      recBtn.addEventListener('click', async () => {
        let pay = Math.max(0, num(document.getElementById('custPayUdhaarInp').value));
        if (pay <= 0) return showToast('Enter positive payment amount.');
        // First settle pending bills chronologically, then opening balance
        const dueBills = cBills.slice().reverse().filter(b => num(b.balanceDue) > 0);
        for (const inv of dueBills) {
          if (pay <= 0) break;
          const take = Math.min(pay, num(inv.balanceDue));
          inv.amountPaid = num(inv.amountPaid) + take;
          inv.balanceDue = Math.max(0, num(inv.grandTotal) - inv.amountPaid);
          inv.paymentStatus = inv.balanceDue <= 1 ? 'PAID' : 'PARTIAL';
          pay -= take;
        }
        if (pay > 0 && num(c.openingBalance) > 0) {
          c.openingBalance = Math.max(0, num(c.openingBalance) - pay);
        }
        await persistState();
        showToast('Udhaar payment recorded!');
        openCustomerProfileModal(c.id);
      });
    }
  }

  function openCustomerModal(editId) {
    const existing = editId ? state.customers.find(x => x.id === editId) : null;
    const c = existing || { name: '', phone: '', address: '', gstinOrPan: '', notes: '', openingBalance: 0 };
    showModal(`
      <h2 style="color:var(--maroon); margin-bottom:10px;">${existing ? 'Edit Customer' : 'Add Customer'}</h2>
      <div class="grid-2">
        <label class="field">Full Name *<input type="text" id="cName" value="${esc(c.name)}" /></label>
        <label class="field">Phone Number<input type="tel" id="cPhone" value="${esc(c.phone)}" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Address / Village<input type="text" id="cAddr" value="${esc(c.address)}" /></label>
        <label class="field">GSTIN / PAN<input type="text" id="cGstin" value="${esc(c.gstinOrPan)}" /></label>
      </div>
      <div class="grid-2">
        <label class="field">Opening Udhaar Balance (₹)<input type="number" id="cOpen" value="${num(c.openingBalance)}" /></label>
        <label class="field">Notes<input type="text" id="cNotes" value="${esc(c.notes)}" /></label>
      </div>
      <div class="row" style="justify-content:flex-end;">
        <button type="button" class="btn btn-outline" id="closeModalBtn">${esc(t('cancel'))}</button>
        <button type="button" class="btn btn-primary" id="saveCustBtn">✓ ${esc(t('save'))}</button>
      </div>
    `);
    document.getElementById('closeModalBtn').addEventListener('click', closeModal);
    document.getElementById('saveCustBtn').addEventListener('click', async () => {
      const name = document.getElementById('cName').value.trim();
      if (!name) return showToast('Enter customer name.');
      const data = {
        id: existing ? existing.id : uid(),
        name,
        phone: document.getElementById('cPhone').value.trim(),
        address: document.getElementById('cAddr').value.trim(),
        gstinOrPan: document.getElementById('cGstin').value.trim(),
        openingBalance: num(document.getElementById('cOpen').value),
        notes: document.getElementById('cNotes').value.trim()
      };
      if (existing) Object.assign(existing, data);
      else state.customers.push(data);
      await persistState();
      closeModal();
      showToast('Customer saved!');
      renderAll();
    });
  }

  // -------------------------------------------------------------------------
  // 6. DAILY & PERIOD SALES REPORTS
  // -------------------------------------------------------------------------
  function renderReports(root) {
    const now = new Date();
    const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    const cutoffs = {
      TODAY: todayStart,
      WEEK: Date.now() - 7 * 86400000,
      MONTH: Date.now() - 30 * 86400000,
      ALL: 0
    };
    const cutoff = cutoffs[uiFilters.reportPeriod] || 0;
    const bills = state.invoices.filter(i => num(i.invoiceDateEpochMs) >= cutoff);

    const grossSales = bills.reduce((a, i) => a + num(i.grandTotal), 0);
    const gstCollected = bills.reduce((a, i) => a + num(i.gstAmount), 0);
    const received = bills.reduce((a, i) => a + num(i.amountPaid), 0);
    const pending = bills.reduce((a, i) => a + Math.max(0, num(i.balanceDue)), 0);

    let goldSoldGrams = 0, silverSoldGrams = 0;
    const byMode = { CASH: 0, UPI: 0, CARD: 0, BANK: 0 };
    bills.forEach(i => {
      byMode[i.paymentMode] = (byMode[i.paymentMode] || 0) + num(i.amountPaid);
      (i.lineItems || []).forEach(li => {
        if (li.metalType === 'SILVER') silverSoldGrams += num(li.netWeightGrams);
        else goldSoldGrams += num(li.netWeightGrams);
      });
    });

    const activeGirvi = state.girviLoans.filter(g => g.status === 'ACTIVE');
    const girviPrincipal = activeGirvi.reduce((a, g) => a + computeGirviSnapshot(g).outstandingPrincipal, 0);
    const girviIntCollected = state.girviLoans.reduce((a, g) => a + num(g.totalInterestPaid), 0);

    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(t('navReports'))} &amp; Daily Summary</h1>
          <p>GST, metal grams sold, payment breakdown &amp; Girvi book</p>
        </div>
        <button type="button" class="btn btn-outline btn-sm" id="btnCopyReport">📋 Copy Text Summary</button>
      </div>

      <div class="chip-row">
        ${[['TODAY', 'Today'], ['WEEK', 'Last 7 Days'], ['MONTH', 'Last 30 Days'], ['ALL', 'All Time']].map(([k, lbl]) => `
          <button type="button" class="chip ${uiFilters.reportPeriod === k ? 'active' : ''}" data-rep-period="${k}">${lbl}</button>
        `).join('')}
      </div>

      <div class="kpi-grid">
        <div class="kpi-card" style="background:var(--emerald-soft);"><div class="k-lbl">Gross Sales (${bills.length} bills)</div><div class="k-val mono" style="color:var(--emerald);">${formatInr(grossSales)}</div><div class="k-sub">Collected: ${formatInr(received)}</div></div>
        <div class="kpi-card" style="background:var(--gold-soft);"><div class="k-lbl">GST Collected</div><div class="k-val mono" style="color:var(--gold);">${formatInr(gstCollected)}</div><div class="k-sub">Pending Udhaar: ${formatInr(pending)}</div></div>
        <div class="kpi-card" style="background:var(--surface);"><div class="k-lbl">Gold Sold</div><div class="k-val mono" style="color:var(--maroon);">${formatGrams(goldSoldGrams)}</div><div class="k-sub">Silver Sold: ${formatGrams(silverSoldGrams)}</div></div>
        <div class="kpi-card" style="background:var(--surface);"><div class="k-lbl">Girvi Active Principal</div><div class="k-val mono">${formatInr(girviPrincipal)}</div><div class="k-sub">Total Interest Earned: ${formatInr(girviIntCollected)}</div></div>
      </div>

      <div class="card">
        <h3>Payment Mode Breakdown</h3>
        ${Object.entries(byMode).map(([mode, amt]) => {
          const pct = received > 0 ? Math.round((amt / received) * 100) : 0;
          return `
            <div style="margin-bottom:10px;">
              <div class="space-between" style="font-size:13px; margin-bottom:4px;">
                <strong>${mode}</strong>
                <span class="mono">${formatInr(amt)} (${pct}%)</span>
              </div>
              <div style="height:10px; background:var(--surface-alt); border-radius:99px; overflow:hidden;">
                <div style="width:${pct}%; height:100%; background:var(--maroon); border-radius:99px;"></div>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    document.querySelectorAll('[data-rep-period]').forEach(b => b.addEventListener('click', () => {
      uiFilters.reportPeriod = b.getAttribute('data-rep-period');
      renderReports(root);
    }));

    document.getElementById('btnCopyReport').addEventListener('click', async () => {
      const txt = `${state.settings.shopName} — Sales Report (${uiFilters.reportPeriod})\n` +
        `Bills: ${bills.length} | Gross Sales: ${formatInr(grossSales)} | GST: ${formatInr(gstCollected)}\n` +
        `Collected: ${formatInr(received)} | Pending: ${formatInr(pending)}\n` +
        `Gold Sold: ${formatGrams(goldSoldGrams)} | Silver Sold: ${formatGrams(silverSoldGrams)}\n` +
        `Active Girvi Principal: ${formatInr(girviPrincipal)} | Interest Earned: ${formatInr(girviIntCollected)}`;
      try {
        await navigator.clipboard.writeText(txt);
        showToast('Report summary copied to clipboard!');
      } catch (_) {
        showToast('Report ready.');
      }
    });
  }

  // -------------------------------------------------------------------------
  // 7. SETTINGS, LANGUAGE & USB PENDRIVE JSON EXPORT/IMPORT
  // -------------------------------------------------------------------------
  function renderSettings(root) {
    const s = state.settings;
    root.innerHTML = `
      <div class="top-header">
        <div>
          <h1>${esc(t('navSettings'))} &amp; Backup</h1>
          <p>100% Standalone Offline Storage (IndexedDB + localStorage) — Zero Login Required</p>
        </div>
      </div>

      <div class="card">
        <h3>${esc(t('languageTitle'))}</h3>
        <div class="row">
          <button type="button" class="btn ${lang === 'en' ? 'btn-primary' : 'btn-outline'}" id="setLangEn">English</button>
          <button type="button" class="btn ${lang === 'hi' ? 'btn-primary' : 'btn-outline'}" id="setLangHi">हिन्दी (Hindi)</button>
        </div>
      </div>

      <div class="card" style="border-color:var(--emerald); background:linear-gradient(180deg, #F4FBF8, #FFFFFF);">
        <h3 style="color:var(--emerald);">💾 ${esc(t('backupHeading'))}</h3>
        <p style="font-size:13.5px; color:var(--ink-muted); margin-bottom:14px;">${esc(t('backupDesc'))}</p>
        <div class="row">
          <button type="button" class="btn btn-emerald" id="btnExportJson">⬇ ${esc(t('exportBackup'))}</button>
          <button type="button" class="btn btn-outline" id="btnImportJson">⬆ ${esc(t('importBackup'))}</button>
        </div>
        <div style="font-size:12px; color:var(--ink-muted); margin-top:10px;">
          Records stored locally: <strong>${state.customers.length}</strong> Customers · <strong>${state.inventory.length}</strong> Stock Items · <strong>${state.invoices.length}</strong> Bills · <strong>${state.girviLoans.length}</strong> Girvi Loans
        </div>
      </div>

      <div class="card">
        <h3>${esc(t('shopProfile'))}</h3>
        <div class="grid-2">
          <label class="field">Shop Name<input type="text" id="sShopName" value="${esc(s.shopName)}" /></label>
          <label class="field">Tagline<input type="text" id="sTagline" value="${esc(s.tagline)}" /></label>
        </div>
        <div class="grid-2">
          <label class="field">Owner Name<input type="text" id="sOwner" value="${esc(s.ownerName)}" /></label>
          <label class="field">Phone Number<input type="tel" id="sPhone" value="${esc(s.phone)}" /></label>
        </div>
        <div class="grid-2">
          <label class="field">GSTIN<input type="text" id="sGstin" value="${esc(s.gstin)}" /></label>
          <label class="field">Shop Address<input type="text" id="sAddress" value="${esc(s.address)}" /></label>
        </div>
        <div class="grid-3">
          <label class="field">Invoice Prefix<input type="text" id="sPrefix" value="${esc(s.invoicePrefix)}" /></label>
          <label class="field">Next Invoice #<input type="number" id="sNextInv" value="${num(s.nextInvoiceNumber, 1001)}" /></label>
          <label class="field">Default GST %<input type="number" step="0.1" id="sGst" value="${num(s.defaultGstPercent, 3)}" /></label>
        </div>
        <div class="grid-3">
          <label class="field">Default Making %<input type="number" step="0.1" id="sMaking" value="${num(s.defaultMakingPercent, 10)}" /></label>
          <label class="field">22K Multiplier<input type="number" step="0.0001" id="sF22" value="${num(s.purity22kFactor, 0.9167)}" /></label>
          <label class="field">18K Multiplier<input type="number" step="0.0001" id="sF18" value="${num(s.purity18kFactor, 0.75)}" /></label>
        </div>
        <button type="button" class="btn btn-primary" id="btnSaveSettings">✓ Save Shop Settings</button>
      </div>
    `;

    document.getElementById('setLangEn').addEventListener('click', () => setLang('en'));
    document.getElementById('setLangHi').addEventListener('click', () => setLang('hi'));
    document.getElementById('btnExportJson').addEventListener('click', exportBackupJson);
    document.getElementById('btnImportJson').addEventListener('click', () => document.getElementById('jsonFileInput').click());

    document.getElementById('btnSaveSettings').addEventListener('click', async () => {
      Object.assign(state.settings, {
        shopName: document.getElementById('sShopName').value.trim() || 'Ashutosh Jewellers',
        tagline: document.getElementById('sTagline').value.trim(),
        ownerName: document.getElementById('sOwner').value.trim(),
        phone: document.getElementById('sPhone').value.trim(),
        gstin: document.getElementById('sGstin').value.trim(),
        address: document.getElementById('sAddress').value.trim(),
        invoicePrefix: document.getElementById('sPrefix').value.trim() || 'AJ',
        nextInvoiceNumber: Math.max(1, num(document.getElementById('sNextInv').value, 1001)),
        defaultGstPercent: Math.max(0, num(document.getElementById('sGst').value, 3)),
        defaultMakingPercent: Math.max(0, num(document.getElementById('sMaking').value, 10)),
        purity22kFactor: num(document.getElementById('sF22').value, 0.9167),
        purity18kFactor: num(document.getElementById('sF18').value, 0.75)
      });
      await persistState();
      showToast('Shop settings saved offline!');
      renderAll();
    });
  }

  async function exportBackupJson() {
    const cleanShop = (state.settings.shopName || 'Ashutosh_Jewellers').replace(/[^A-Za-z0-9]+/g, '_').replace(/^_|_$/g, '').slice(0, 24) || 'SwarnaDesk';
    const stamp = new Date().toISOString().replace(/[-:T]/g, '').slice(0, 12);
    const filename = `${cleanShop}_Backup_${stamp}.json`;

    const payload = {
      app: 'SwarnaDesk',
      schemaVersion: 1,
      exportedAtEpochMs: Date.now(),
      settings: state.settings,
      customers: state.customers,
      inventory: state.inventory,
      invoices: state.invoices,
      girviLoans: state.girviLoans
    };
    const jsonText = JSON.stringify(payload, null, 2);

    if (window.showSaveFilePicker) {
      try {
        const handle = await window.showSaveFilePicker({
          suggestedName: filename,
          types: [{ description: 'SwarnaDesk JSON Backup', accept: { 'application/json': ['.json'] } }]
        });
        const writable = await handle.createWritable();
        await writable.write(jsonText);
        await writable.close();
        showToast(`Backup saved to ${filename}!`);
        return;
      } catch (err) {
        if (err && err.name === 'AbortError') return;
      }
    }

    const blob = new Blob([jsonText], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1500);
    showToast(`Backup downloaded: ${filename}`);
  }

  function handleJsonImportFile(file) {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = async () => {
      try {
        const parsed = JSON.parse(String(reader.result || '{}'));
        if (!parsed || typeof parsed !== 'object' || (!parsed.settings && !parsed.invoices && !parsed.girviLoans)) {
          return showToast('Invalid SwarnaDesk backup file.');
        }
        const totalRecs = (parsed.customers?.length || 0) + (parsed.inventory?.length || 0) + (parsed.invoices?.length || 0) + (parsed.girviLoans?.length || 0);
        if (!confirm(`Restore backup containing ${totalRecs} records? Current local data will be replaced.`)) return;
        state = normalizeState(parsed);
        await persistState();
        showToast(`Backup restored (${totalRecs} records)!`);
        renderAll();
      } catch (_) {
        showToast('Could not parse JSON backup file.');
      }
    };
    reader.readAsText(file);
  }

  // -------------------------------------------------------------------------
  // Modal Helpers & Language Switch
  // -------------------------------------------------------------------------
  function showModal(innerHtml) {
    const root = document.getElementById('modalRoot');
    root.innerHTML = `<div class="modal-backdrop" id="modalBackdrop"><div class="modal-box">${innerHtml}</div></div>`;
    document.getElementById('modalBackdrop').addEventListener('click', (e) => {
      if (e.target.id === 'modalBackdrop') {
        stopWebcam();
        closeModal();
      }
    });
  }

  function closeModal() {
    stopWebcam();
    document.getElementById('modalRoot').innerHTML = '';
  }

  function setLang(code) {
    lang = code === 'hi' ? 'hi' : 'en';
    try { localStorage.setItem(LANG_KEY, lang); } catch (_) {}
    renderAll();
  }

  // -------------------------------------------------------------------------
  // Bootstrap & PWA Service Worker Registration
  // -------------------------------------------------------------------------
  async function init() {
    document.getElementById('btnLangEn').addEventListener('click', () => setLang('en'));
    document.getElementById('btnLangHi').addEventListener('click', () => setLang('hi'));
    document.getElementById('jsonFileInput').addEventListener('change', e => {
      handleJsonImportFile(e.target.files && e.target.files[0]);
      e.target.value = '';
    });

    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      deferredInstallPrompt = e;
      document.getElementById('installBanner').classList.add('show');
    });
    document.getElementById('btnInstallPwa').addEventListener('click', async () => {
      if (!deferredInstallPrompt) return;
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      document.getElementById('installBanner').classList.remove('show');
    });
    document.getElementById('btnDismissInstall').addEventListener('click', () => {
      document.getElementById('installBanner').classList.remove('show');
    });

    if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.protocol === 'http:')) {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    }

    await loadState();
    renderAll();
  }

  document.addEventListener('DOMContentLoaded', init);
})();
