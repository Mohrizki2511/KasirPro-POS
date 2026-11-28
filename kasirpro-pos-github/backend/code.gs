const API_VERSION = '1.0.0';
const TIMEZONE = 'Asia/Jakarta';
const SPREADSHEET = SpreadsheetApp.getActiveSpreadsheet();

const SCHEMA = {
  users: [
    { name: 'id', type: 'text' },
    { name: 'username', type: 'text' },
    { name: 'fullName', type: 'text' },
    { name: 'pinHash', type: 'text' },
    { name: 'role', type: 'text' },
    { name: 'isActive', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  products: [
    { name: 'id', type: 'text' },
    { name: 'clientId', type: 'text' },
    { name: 'sku', type: 'text' },
    { name: 'name', type: 'text' },
    { name: 'category', type: 'text' },
    { name: 'costPrice', type: 'number' },
    { name: 'sellPrice', type: 'number' },
    { name: 'stock', type: 'number' },
    { name: 'minStock', type: 'number' },
    { name: 'unit', type: 'text' },
    { name: 'isActive', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  customers: [
    { name: 'id', type: 'text' },
    { name: 'clientId', type: 'text' },
    { name: 'name', type: 'text' },
    { name: 'phone', type: 'text' },
    { name: 'points', type: 'number' },
    { name: 'totalSpent', type: 'number' },
    { name: 'notes', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  transactions: [
    { name: 'id', type: 'text' },
    { name: 'clientId', type: 'text' },
    { name: 'trxDate', type: 'text' },
    { name: 'shiftId', type: 'text' },
    { name: 'cashierUsername', type: 'text' },
    { name: 'customerId', type: 'text' },
    { name: 'customerName', type: 'text' },
    { name: 'itemsJson', type: 'text' },
    { name: 'subtotal', type: 'number' },
    { name: 'discountAmount', type: 'number' },
    { name: 'taxAmount', type: 'number' },
    { name: 'grandTotal', type: 'number' },
    { name: 'totalCost', type: 'number' },
    { name: 'paymentMethod', type: 'text' },
    { name: 'amountPaid', type: 'number' },
    { name: 'changeAmount', type: 'number' },
    { name: 'status', type: 'text' },
    { name: 'voidReason', type: 'text' },
    { name: 'notes', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  stock_logs: [
    { name: 'id', type: 'text' },
    { name: 'clientId', type: 'text' },
    { name: 'productId', type: 'text' },
    { name: 'productName', type: 'text' },
    { name: 'type', type: 'text' },
    { name: 'qtyChange', type: 'number' },
    { name: 'stockBefore', type: 'number' },
    { name: 'stockAfter', type: 'number' },
    { name: 'referenceId', type: 'text' },
    { name: 'notes', type: 'text' },
    { name: 'createdBy', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  shifts: [
    { name: 'id', type: 'text' },
    { name: 'clientId', type: 'text' },
    { name: 'cashierUsername', type: 'text' },
    { name: 'openedAt', type: 'date' },
    { name: 'closedAt', type: 'date' },
    { name: 'openingCash', type: 'number' },
    { name: 'expectedCash', type: 'number' },
    { name: 'actualCash', type: 'number' },
    { name: 'cashDifference', type: 'number' },
    { name: 'totalSales', type: 'number' },
    { name: 'status', type: 'text' },
    { name: 'notes', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  expenses: [
    { name: 'id', type: 'text' },
    { name: 'clientId', type: 'text' },
    { name: 'expenseDate', type: 'text' },
    { name: 'category', type: 'text' },
    { name: 'description', type: 'text' },
    { name: 'amount', type: 'number' },
    { name: 'createdBy', type: 'text' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ],
  store_settings: [
    { name: 'id', type: 'text' },
    { name: 'storeName', type: 'text' },
    { name: 'storeAddress', type: 'text' },
    { name: 'storePhone', type: 'text' },
    { name: 'receiptFooter', type: 'text' },
    { name: 'taxPercent', type: 'number' },
    { name: 'pointsPerAmount', type: 'number' },
    { name: 'createdAt', type: 'date' },
    { name: 'updatedAt', type: 'date' },
    { name: 'isDeleted', type: 'text' }
  ]
};

const CACHE_TTL_SECONDS = 300;
const CACHE_KEY_STORE_SETTINGS = 'KASIRPRO_STORE_SETTINGS';
const CACHE_KEY_CATEGORIES = 'KASIRPRO_PRODUCT_CATEGORIES';
const TOKEN_TTL_MS = 7 * 24 * 60 * 60 * 1000;
const LOGIN_MAX_ATTEMPTS = 5;
const LOGIN_LOCK_SECONDS = 900;

const ADMIN_ONLY_ACTIONS = {
  getUsers: true,
  saveUser: true,
  deleteUser: true,
  saveStoreSettings: true,
  saveProduct: true,
  deleteProduct: true,
  adjustStock: true,
  deleteCustomer: true,
  voidTransaction: true,
  deleteExpense: true
};

const ACTION_HANDLERS = {
  ping: handlePing_,
  login: handleLogin_,
  logout: handleLogout_,
  changePin: handleChangePin_,
  getUsers: handleGetUsers_,
  saveUser: handleSaveUser_,
  deleteUser: handleDeleteUser_,
  getStoreSettings: handleGetStoreSettings_,
  saveStoreSettings: handleSaveStoreSettings_,
  getProducts: handleGetProducts_,
  saveProduct: handleSaveProduct_,
  deleteProduct: handleDeleteProduct_,
  adjustStock: handleAdjustStock_,
  getStockLogs: handleGetStockLogs_,
  getCustomers: handleGetCustomers_,
  saveCustomer: handleSaveCustomer_,
  deleteCustomer: handleDeleteCustomer_,
  getActiveShift: handleGetActiveShift_,
  openShift: handleOpenShift_,
  closeShift: handleCloseShift_,
  getShifts: handleGetShifts_,
  createTransaction: handleCreateTransaction_,
  getTransactions: handleGetTransactions_,
  voidTransaction: handleVoidTransaction_,
  getExpenses: handleGetExpenses_,
  saveExpense: handleSaveExpense_,
  deleteExpense: handleDeleteExpense_,
  getDashboardSummary: handleGetDashboardSummary_,
  getUpdates: handleGetUpdates_
};

function respond_(success, message, data) {
  const output = {
    success: Boolean(success),
    message: String(message || ''),
    data: data === undefined ? null : data
  };
  return ContentService
    .createTextOutput(JSON.stringify(output))
    .setMimeType(ContentService.MimeType.JSON);
}

function doGet(e) {
  try {
    const params = (e && e.parameter) ? e.parameter : {};
    if (params.token) {
      return respond_(false, 'Token tidak boleh dikirim melalui URL', { code: 'VALIDATION' });
    }
    if (params.action && params.action !== 'ping') {
      return respond_(false, 'Gunakan method POST untuk action ini', { code: 'VALIDATION' });
    }
    return handlePing_({});
  } catch (err) {
    Logger.log('[doGet Error] ' + err.message + '\n' + err.stack);
    return respond_(false, 'Terjadi kesalahan internal pada server', null);
  }
}

function doPost(e) {
  try {
    const queryParams = (e && e.parameter) ? e.parameter : {};
    if (queryParams.token) {
      return respond_(false, 'Token tidak boleh dikirim melalui URL', { code: 'VALIDATION' });
    }

    if (!e || !e.postData || !e.postData.contents) {
      return respond_(false, 'Body request tidak boleh kosong', { code: 'VALIDATION' });
    }

    let requestBody;
    try {
      requestBody = JSON.parse(e.postData.contents);
    } catch (parseErr) {
      return respond_(false, 'Format JSON tidak valid', { code: 'VALIDATION' });
    }

    if (!requestBody || typeof requestBody !== 'object') {
      return respond_(false, 'Struktur request tidak valid', { code: 'VALIDATION' });
    }

    const action = typeof requestBody.action === 'string' ? requestBody.action.trim() : '';
    const token = typeof requestBody.token === 'string' ? requestBody.token.trim() : '';
    const payload = (requestBody.payload && typeof requestBody.payload === 'object' && !Array.isArray(requestBody.payload))
      ? requestBody.payload
      : {};

    if (!action || !Object.prototype.hasOwnProperty.call(ACTION_HANDLERS, action)) {
      return respond_(false, 'Action tidak dikenal', null);
    }

    let authUser = null;
    if (action !== 'ping' && action !== 'login') {
      authUser = validateToken_(token);
      if (!authUser) {
        return respond_(false, 'Sesi tidak valid atau telah berakhir', { code: 'AUTH' });
      }
      if (ADMIN_ONLY_ACTIONS[action] && authUser.role !== 'admin') {
        return respond_(false, 'Akses ditolak. Fitur ini khusus admin.', { code: 'FORBIDDEN' });
      }
    }

    const handler = ACTION_HANDLERS[action];
    return handler(payload, authUser, token);
  } catch (err) {
    Logger.log('[doPost Error] ' + err.message + '\n' + err.stack);
    return respond_(false, 'Terjadi kesalahan internal pada server', null);
  }
}

// ============================================================================
// AUTH & SECURITY HELPERS
// ============================================================================

function sha256Hex_(input) {
  const digest = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, String(input), Utilities.Charset.UTF_8);
  return digest.map(function(b) {
    const v = b < 0 ? b + 256 : b;
    return ('0' + v.toString(16)).slice(-2);
  }).join('');
}

function getPinSalt_() {
  const props = PropertiesService.getScriptProperties();
  let salt = props.getProperty('PIN_SALT');
  if (!salt) {
    salt = Utilities.getUuid().replace(/-/g, '') + Utilities.getUuid().replace(/-/g, '');
    props.setProperty('PIN_SALT', salt);
  }
  return salt;
}

function hashPin_(pin) {
  return sha256Hex_(getPinSalt_() + String(pin));
}

function validateToken_(token) {
  if (!token || typeof token !== 'string' || token.length < 16 || token.length > 200) {
    return null;
  }
  const props = PropertiesService.getScriptProperties();
  const tokenKey = 'TOKEN_' + sha256Hex_(token);
  const rawSession = props.getProperty(tokenKey);
  if (!rawSession) {
    return null;
  }

  let session;
  try {
    session = JSON.parse(rawSession);
  } catch (err) {
    props.deleteProperty(tokenKey);
    return null;
  }

  if (!session || !session.expiresAt || Number(session.expiresAt) <= Date.now()) {
    props.deleteProperty(tokenKey);
    return null;
  }

  const usersData = readSheetRows_('users');
  const activeUser = usersData.rows.find(function(u) {
    return u.isDeleted !== 'TRUE' &&
      u.isActive === 'TRUE' &&
      u.username === session.username;
  });

  if (!activeUser) {
    props.deleteProperty(tokenKey);
    return null;
  }

  return {
    id: activeUser.id,
    username: activeUser.username,
    fullName: activeUser.fullName,
    role: activeUser.role
  };
}

function cleanupExpiredTokens_() {
  const props = PropertiesService.getScriptProperties();
  const allProps = props.getProperties();
  const nowMs = Date.now();
  Object.keys(allProps).forEach(function(key) {
    if (key.indexOf('TOKEN_') === 0) {
      try {
        const parsed = JSON.parse(allProps[key]);
        if (!parsed || !parsed.expiresAt || Number(parsed.expiresAt) <= nowMs) {
          props.deleteProperty(key);
        }
      } catch (e) {
        props.deleteProperty(key);
      }
    }
  });
}

function sanitizeUserOutput_(userRow) {
  return {
    id: userRow.id,
    username: userRow.username,
    fullName: userRow.fullName,
    role: userRow.role,
    isActive: userRow.isActive,
    createdAt: userRow.createdAt,
    updatedAt: userRow.updatedAt,
    isDeleted: userRow.isDeleted
  };
}

// ============================================================================
// DATE, ID, SANITIZATION & SHEET DATA LAYER HELPERS
// ============================================================================

function nowTimestamp_() {
  return Utilities.formatDate(new Date(), TIMEZONE, 'yyyy-MM-dd HH:mm:ss');
}

function todayBusinessDate_() {
  return Utilities.formatDate(new Date(), TIMEZONE, 'dd/MM/yyyy');
}

function nextDailyId_(prefix) {
  const dateKey = Utilities.formatDate(new Date(), TIMEZONE, 'yyyyMMdd');
  const propKey = 'COUNTER_' + prefix + '_' + dateKey;
  const props = PropertiesService.getScriptProperties();
  const current = parseInt(props.getProperty(propKey), 10) || 0;
  const next = current + 1;
  props.setProperty(propKey, String(next));
  const padded = next < 10000 ? ('0000' + next).slice(-4) : String(next);
  return prefix + '-' + dateKey + '-' + padded;
}

function nextMasterId_(prefix) {
  const ts = Utilities.formatDate(new Date(), TIMEZONE, 'yyyyMMddHHmmss');
  const rand = Math.floor(1000 + Math.random() * 9000);
  return prefix + '-' + ts + rand;
}

function sanitizeStringForSheet_(val) {
  const str = String(val === null || val === undefined ? '' : val);
  return /^[=+\-@]/.test(str) ? '\'' + str : str;
}

function parseNumber_(val, fallback) {
  if (typeof val === 'number' && !isNaN(val) && isFinite(val)) {
    return val;
  }
  if (typeof val === 'string' && val.trim() !== '') {
    const num = Number(val.trim());
    if (!isNaN(num) && isFinite(num)) {
      return num;
    }
  }
  return fallback !== undefined ? fallback : 0;
}

function normalizeBooleanString_(val, defaultVal) {
  if (val === true || val === 'TRUE' || val === 'true' || val === '1' || val === 1) {
    return 'TRUE';
  }
  if (val === false || val === 'FALSE' || val === 'false' || val === '0' || val === 0) {
    return 'FALSE';
  }
  return defaultVal;
}

function parseDateComparable_(dateStr) {
  if (!dateStr || typeof dateStr !== 'string') return '';
  const clean = dateStr.trim().split(' ')[0];
  // dd/MM/yyyy -> yyyyMMdd
  const dmy = clean.match(/^(\d{2})\/(\d{2})\/(\d{4})$/);
  if (dmy) {
    return dmy[3] + dmy[2] + dmy[1];
  }
  // yyyy-MM-dd -> yyyyMMdd
  const ymd = clean.match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (ymd) {
    return ymd[1] + ymd[2] + ymd[3];
  }
  return '';
}

function normalizeBusinessDate_(dateStr) {
  if (!dateStr || typeof dateStr !== 'string' || !dateStr.trim()) {
    return todayBusinessDate_();
  }
  const clean = dateStr.trim();
  const dmy = clean.match(/^(\d{2})\/(\d{2})\/(\d{4})$/);
  if (dmy) {
    return clean;
  }
  const ymd = clean.match(/^(\d{4})-(\d{2})-(\d{2})$/);
  if (ymd) {
    return ymd[3] + '/' + ymd[2] + '/' + ymd[1];
  }
  return null;
}

function getSheetOrThrow_(sheetName) {
  const sheet = SPREADSHEET.getSheetByName(sheetName);
  if (!sheet) {
    throw new Error('Sheet "' + sheetName + '" tidak ditemukan. Jalankan setupDatabase() terlebih dahulu.');
  }
  return sheet;
}

function readSheetRows_(sheetName) {
  const sheet = getSheetOrThrow_(sheetName);
  const schemaCols = SCHEMA[sheetName];
  const lastRow = sheet.getLastRow();
  const lastCol = sheet.getLastColumn();

  if (lastRow === 0 || lastCol === 0) {
    return { sheet: sheet, colMap: {}, numCols: 0, rows: [] };
  }

  const headers = sheet.getRange(1, 1, 1, lastCol).getDisplayValues()[0];
  const colMap = {};
  headers.forEach(function(h, idx) {
    colMap[String(h).trim()] = idx;
  });

  if (lastRow <= 1) {
    return { sheet: sheet, colMap: colMap, numCols: lastCol, rows: [] };
  }

  const numDataRows = lastRow - 1;
  const displayGrid = sheet.getRange(2, 1, numDataRows, lastCol).getDisplayValues();
  const rawGrid = sheet.getRange(2, 1, numDataRows, lastCol).getValues();

  const rows = [];
  for (let r = 0; r < numDataRows; r++) {
    const obj = { _rowIndex: r + 2 };
    for (let c = 0; c < schemaCols.length; c++) {
      const colDef = schemaCols[c];
      const idx = colMap[colDef.name];
      if (idx === undefined) {
        obj[colDef.name] = colDef.type === 'number' ? 0 : '';
      } else if (colDef.type === 'number') {
        const rawVal = rawGrid[r][idx];
        if (typeof rawVal === 'number' && !isNaN(rawVal) && isFinite(rawVal)) {
          obj[colDef.name] = rawVal;
        } else {
          const dispVal = String(displayGrid[r][idx] || '').replace(/,/g, '').trim();
          const parsed = Number(dispVal);
          obj[colDef.name] = (!isNaN(parsed) && isFinite(parsed)) ? parsed : 0;
        }
      } else {
        obj[colDef.name] = String(displayGrid[r][idx] || '');
      }
    }
    rows.push(obj);
  }

  return {
    sheet: sheet,
    colMap: colMap,
    numCols: lastCol,
    rows: rows
  };
}

function buildSheetRowArray_(sheetName, colMap, numCols, rowObj) {
  const schemaCols = SCHEMA[sheetName];
  const typeMap = {};
  schemaCols.forEach(function(c) {
    typeMap[c.name] = c.type;
  });

  const arr = new Array(numCols).fill('');
  Object.keys(colMap).forEach(function(colName) {
    const idx = colMap[colName];
    const val = Object.prototype.hasOwnProperty.call(rowObj, colName) ? rowObj[colName] : '';
    if (typeMap[colName] === 'number') {
      arr[idx] = parseNumber_(val, 0);
    } else {
      arr[idx] = sanitizeStringForSheet_(val);
    }
  });
  return arr;
}

function updateSingleRow_(sheetName, sheetMeta, rowObj) {
  const rowArr = buildSheetRowArray_(sheetName, sheetMeta.colMap, sheetMeta.numCols, rowObj);
  sheetMeta.sheet.getRange(rowObj._rowIndex, 1, 1, sheetMeta.numCols).setValues([rowArr]);
}

function appendRowsBatch_(sheetName, sheetMeta, rowObjs) {
  if (!rowObjs || rowObjs.length === 0) return;
  const matrix = rowObjs.map(function(obj) {
    return buildSheetRowArray_(sheetName, sheetMeta.colMap, sheetMeta.numCols, obj);
  });
  const startRow = sheetMeta.sheet.getLastRow() + 1;
  sheetMeta.sheet.getRange(startRow, 1, matrix.length, sheetMeta.numCols).setValues(matrix);
}

function stripInternalKeys_(obj) {
  if (!obj) return null;
  const clean = {};
  Object.keys(obj).forEach(function(k) {
    if (k !== '_rowIndex') {
      clean[k] = obj[k];
    }
  });
  return clean;
}

function paginateList_(list, payload) {
  const offset = Math.max(0, parseInt(payload.offset, 10) || 0);
  const rawLimit = parseInt(payload.limit, 10);
  const limit = (!isNaN(rawLimit) && rawLimit > 0) ? Math.min(500, rawLimit) : 50;
  const total = list.length;
  const items = list.slice(offset, offset + limit).map(stripInternalKeys_);
  const hasMore = offset + items.length < total;
  return {
    items: items,
    total: total,
    hasMore: hasMore
  };
}

function withWriteLock_(callback) {
  const lock = LockService.getScriptLock();
  if (!lock.tryLock(30000)) {
    return respond_(false, 'Server sedang sibuk, silakan coba sesaat lagi', { code: 'BUSY' });
  }
  try {
    return callback();
  } finally {
    lock.releaseLock();
  }
}

function getStoreSettingsCached_() {
  const cache = CacheService.getScriptCache();
  const cached = cache.get(CACHE_KEY_STORE_SETTINGS);
  if (cached) {
    try {
      return JSON.parse(cached);
    } catch (e) {
      cache.remove(CACHE_KEY_STORE_SETTINGS);
    }
  }

  const meta = readSheetRows_('store_settings');
  const activeRow = meta.rows.find(function(r) {
    return r.isDeleted !== 'TRUE';
  });

  const settings = activeRow ? stripInternalKeys_(activeRow) : {
    id: 'SET-DEFAULT',
    storeName: 'KasirPro Store',
    storeAddress: '',
    storePhone: '',
    receiptFooter: '',
    taxPercent: 0,
    pointsPerAmount: 0,
    createdAt: '',
    updatedAt: '',
    isDeleted: 'FALSE'
  };

  cache.put(CACHE_KEY_STORE_SETTINGS, JSON.stringify(settings), CACHE_TTL_SECONDS);
  return settings;
}

function getProductCategoriesCached_(activeProducts) {
  const cache = CacheService.getScriptCache();
  const cached = cache.get(CACHE_KEY_CATEGORIES);
  if (cached) {
    try {
      return JSON.parse(cached);
    } catch (e) {
      cache.remove(CACHE_KEY_CATEGORIES);
    }
  }

  const products = activeProducts || readSheetRows_('products').rows.filter(function(p) {
    return p.isDeleted !== 'TRUE';
  });

  const catMap = {};
  products.forEach(function(p) {
    const cat = String(p.category || '').trim();
    if (cat) {
      catMap[cat] = true;
    }
  });
  const categories = Object.keys(catMap).sort(function(a, b) {
    return a.localeCompare(b);
  });

  cache.put(CACHE_KEY_CATEGORIES, JSON.stringify(categories), CACHE_TTL_SECONDS);
  return categories;
}

function invalidateMasterCaches_() {
  const cache = CacheService.getScriptCache();
  cache.remove(CACHE_KEY_STORE_SETTINGS);
  cache.remove(CACHE_KEY_CATEGORIES);
}

// ============================================================================
// ACTION HANDLERS (1 - 29)
// ============================================================================

// 1. ping
function handlePing_() {
  return respond_(true, 'OK', {
    apiVersion: API_VERSION,
    serverTime: nowTimestamp_()
  });
}

// 2. login
function handleLogin_(payload) {
  const username = typeof payload.username === 'string' ? payload.username.trim() : '';
  const pin = (typeof payload.pin === 'string' || typeof payload.pin === 'number')
    ? String(payload.pin).trim()
    : '';

  if (!username || !pin) {
    return respond_(false, 'Username dan PIN wajib diisi', { code: 'VALIDATION' });
  }
  if (username.length > 60 || pin.length > 32) {
    return respond_(false, 'Panjang username atau PIN melebihi batas', { code: 'VALIDATION' });
  }

  const cache = CacheService.getScriptCache();
  const userKey = username.toLowerCase();
  const lockKey = 'LOGIN_LOCK_' + userKey;
  const failKey = 'LOGIN_FAIL_' + userKey;

  if (cache.get(lockKey)) {
    return respond_(false, 'Terlalu banyak percobaan gagal. Coba lagi dalam 15 menit.', { code: 'LOCKED' });
  }

  const usersMeta = readSheetRows_('users');
  const matchedUser = usersMeta.rows.find(function(u) {
    return u.isDeleted !== 'TRUE' && String(u.username || '').toLowerCase() === userKey;
  });

  const inputHash = hashPin_(pin);
  const isValid = matchedUser &&
    matchedUser.isActive === 'TRUE' &&
    matchedUser.pinHash === inputHash;

  if (!isValid) {
    const failCount = (parseInt(cache.get(failKey), 10) || 0) + 1;
    if (failCount >= LOGIN_MAX_ATTEMPTS) {
      cache.put(lockKey, '1', LOGIN_LOCK_SECONDS);
      cache.remove(failKey);
      return respond_(false, 'Terlalu banyak percobaan gagal. Coba lagi dalam 15 menit.', { code: 'LOCKED' });
    }
    cache.put(failKey, String(failCount), LOGIN_LOCK_SECONDS);
    return respond_(false, 'Username atau PIN salah', { code: 'AUTH' });
  }

  cache.remove(failKey);
  cache.remove(lockKey);

  cleanupExpiredTokens_();

  const rawToken = Utilities.getUuid() + '-' + Utilities.getUuid();
  const tokenStorageKey = 'TOKEN_' + sha256Hex_(rawToken);
  const sessionData = {
    userId: matchedUser.id,
    username: matchedUser.username,
    fullName: matchedUser.fullName,
    role: matchedUser.role,
    expiresAt: Date.now() + TOKEN_TTL_MS
  };
  PropertiesService.getScriptProperties().setProperty(tokenStorageKey, JSON.stringify(sessionData));

  const storeSettings = getStoreSettingsCached_();

  return respond_(true, 'Login berhasil', {
    token: rawToken,
    user: {
      id: matchedUser.id,
      username: matchedUser.username,
      fullName: matchedUser.fullName,
      role: matchedUser.role
    },
    storeSettings: storeSettings
  });
}

// 3. logout
function handleLogout_(payload, authUser, token) {
  if (token) {
    const tokenStorageKey = 'TOKEN_' + sha256Hex_(token);
    PropertiesService.getScriptProperties().deleteProperty(tokenStorageKey);
  }
  return respond_(true, 'Logout berhasil', { loggedOut: true });
}

// 4. changePin
function handleChangePin_(payload, authUser) {
  const oldPin = (typeof payload.oldPin === 'string' || typeof payload.oldPin === 'number')
    ? String(payload.oldPin).trim()
    : '';
  const newPin = (typeof payload.newPin === 'string' || typeof payload.newPin === 'number')
    ? String(payload.newPin).trim()
    : '';

  if (!oldPin || !newPin) {
    return respond_(false, 'PIN lama dan PIN baru wajib diisi', { code: 'VALIDATION' });
  }
  if (newPin.length < 4 || newPin.length > 20 || /\s/.test(newPin)) {
    return respond_(false, 'PIN baru harus 4-20 karakter tanpa spasi', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const usersMeta = readSheetRows_('users');
    const targetUser = usersMeta.rows.find(function(u) {
      return u.isDeleted !== 'TRUE' && u.id === authUser.id;
    });

    if (!targetUser) {
      return respond_(false, 'Akun pengguna tidak ditemukan', { code: 'AUTH' });
    }

    if (targetUser.pinHash !== hashPin_(oldPin)) {
      return respond_(false, 'PIN lama tidak sesuai', { code: 'VALIDATION' });
    }

    targetUser.pinHash = hashPin_(newPin);
    targetUser.updatedAt = nowTimestamp_();
    updateSingleRow_('users', usersMeta, targetUser);
    SpreadsheetApp.flush();

    return respond_(true, 'PIN berhasil diubah', { changed: true });
  });
}

// 5. getUsers
function handleGetUsers_() {
  const usersMeta = readSheetRows_('users');
  const items = usersMeta.rows
    .filter(function(u) { return u.isDeleted !== 'TRUE'; })
    .map(sanitizeUserOutput_);

  return respond_(true, 'Daftar user berhasil dimuat', { items: items });
}

// 6. saveUser
function handleSaveUser_(payload, authUser) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  const username = typeof payload.username === 'string' ? payload.username.trim() : '';
  const fullName = typeof payload.fullName === 'string' ? payload.fullName.trim() : '';
  const pin = (typeof payload.pin === 'string' || typeof payload.pin === 'number')
    ? String(payload.pin).trim()
    : '';
  const role = typeof payload.role === 'string' ? payload.role.trim().toLowerCase() : '';
  const isActive = normalizeBooleanString_(payload.isActive, 'TRUE');

  if (!username || username.length < 3 || username.length > 50 || !/^[a-zA-Z0-9._-]+$/.test(username)) {
    return respond_(false, 'Username harus 3-50 karakter (huruf, angka, titik, underscore, atau strip)', { code: 'VALIDATION' });
  }
  if (!fullName || fullName.length > 100) {
    return respond_(false, 'Nama lengkap wajib diisi (maksimal 100 karakter)', { code: 'VALIDATION' });
  }
  if (role !== 'admin' && role !== 'kasir') {
    return respond_(false, 'Role harus bernilai admin atau kasir', { code: 'VALIDATION' });
  }
  if (!id && !pin) {
    return respond_(false, 'PIN wajib diisi untuk user baru', { code: 'VALIDATION' });
  }
  if (pin && (pin.length < 4 || pin.length > 20 || /\s/.test(pin))) {
    return respond_(false, 'PIN harus 4-20 karakter tanpa spasi', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const usersMeta = readSheetRows_('users');
    const now = nowTimestamp_();

    const duplicate = usersMeta.rows.find(function(u) {
      return u.isDeleted !== 'TRUE' &&
        u.id !== id &&
        String(u.username || '').toLowerCase() === username.toLowerCase();
    });
    if (duplicate) {
      return respond_(false, 'Username sudah digunakan oleh akun lain', { code: 'VALIDATION' });
    }

    if (id) {
      const existing = usersMeta.rows.find(function(u) {
        return u.isDeleted !== 'TRUE' && u.id === id;
      });
      if (!existing) {
        return respond_(false, 'User tidak ditemukan', { code: 'VALIDATION' });
      }
      if (existing.id === authUser.id && isActive === 'FALSE') {
        return respond_(false, 'Tidak dapat menonaktifkan akun sendiri', { code: 'VALIDATION' });
      }
      if (existing.id === authUser.id && role !== 'admin') {
        return respond_(false, 'Tidak dapat mengubah role akun sendiri', { code: 'VALIDATION' });
      }

      existing.username = username;
      existing.fullName = fullName;
      if (pin) {
        existing.pinHash = hashPin_(pin);
      }
      existing.role = role;
      existing.isActive = isActive;
      existing.updatedAt = now;

      updateSingleRow_('users', usersMeta, existing);
      SpreadsheetApp.flush();

      return respond_(true, 'Data user berhasil diperbarui', {
        user: sanitizeUserOutput_(existing)
      });
    } else {
      const newUser = {
        id: nextMasterId_('USR'),
        username: username,
        fullName: fullName,
        pinHash: hashPin_(pin),
        role: role,
        isActive: isActive,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      };
      appendRowsBatch_('users', usersMeta, [newUser]);
      SpreadsheetApp.flush();

      return respond_(true, 'User baru berhasil ditambahkan', {
        user: sanitizeUserOutput_(newUser)
      });
    }
  });
}

// 7. deleteUser
function handleDeleteUser_(payload, authUser) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  if (!id) {
    return respond_(false, 'ID user wajib diisi', { code: 'VALIDATION' });
  }
  if (id === authUser.id) {
    return respond_(false, 'Tidak dapat menghapus akun sendiri', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const usersMeta = readSheetRows_('users');
    const target = usersMeta.rows.find(function(u) {
      return u.isDeleted !== 'TRUE' && u.id === id;
    });
    if (!target) {
      return respond_(false, 'User tidak ditemukan', { code: 'VALIDATION' });
    }

    target.isDeleted = 'TRUE';
    target.isActive = 'FALSE';
    target.updatedAt = nowTimestamp_();
    updateSingleRow_('users', usersMeta, target);
    SpreadsheetApp.flush();

    return respond_(true, 'User berhasil dihapus', {
      id: id,
      isDeleted: 'TRUE'
    });
  });
}

// 8. getStoreSettings
function handleGetStoreSettings_() {
  const settings = getStoreSettingsCached_();
  return respond_(true, 'Pengaturan toko berhasil dimuat', { settings: settings });
}

// 9. saveStoreSettings
function handleSaveStoreSettings_(payload) {
  const storeName = typeof payload.storeName === 'string' ? payload.storeName.trim() : '';
  const storeAddress = typeof payload.storeAddress === 'string' ? payload.storeAddress.trim() : '';
  const storePhone = typeof payload.storePhone === 'string' ? payload.storePhone.trim() : '';
  const receiptFooter = typeof payload.receiptFooter === 'string' ? payload.receiptFooter.trim() : '';
  const taxPercent = parseNumber_(payload.taxPercent, 0);
  const pointsPerAmount = parseNumber_(payload.pointsPerAmount, 0);

  if (!storeName || storeName.length > 120) {
    return respond_(false, 'Nama toko wajib diisi (maksimal 120 karakter)', { code: 'VALIDATION' });
  }
  if (storeAddress.length > 300 || storePhone.length > 30 || receiptFooter.length > 300) {
    return respond_(false, 'Panjang teks pengaturan melebihi batas', { code: 'VALIDATION' });
  }
  if (taxPercent < 0 || taxPercent > 100) {
    return respond_(false, 'Persentase pajak harus antara 0 dan 100', { code: 'VALIDATION' });
  }
  if (pointsPerAmount < 0) {
    return respond_(false, 'Rasio poin tidak boleh negatif', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('store_settings');
    const now = nowTimestamp_();
    let target = meta.rows.find(function(r) {
      return r.isDeleted !== 'TRUE';
    });

    if (target) {
      target.storeName = storeName;
      target.storeAddress = storeAddress;
      target.storePhone = storePhone;
      target.receiptFooter = receiptFooter;
      target.taxPercent = taxPercent;
      target.pointsPerAmount = pointsPerAmount;
      target.updatedAt = now;

      updateSingleRow_('store_settings', meta, target);
    } else {
      target = {
        id: 'SET-DEFAULT',
        storeName: storeName,
        storeAddress: storeAddress,
        storePhone: storePhone,
        receiptFooter: receiptFooter,
        taxPercent: taxPercent,
        pointsPerAmount: pointsPerAmount,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      };
      appendRowsBatch_('store_settings', meta, [target]);
    }

    SpreadsheetApp.flush();
    CacheService.getScriptCache().remove(CACHE_KEY_STORE_SETTINGS);

    return respond_(true, 'Pengaturan toko berhasil disimpan', {
      settings: stripInternalKeys_(target)
    });
  });
}

// 10. getProducts
function handleGetProducts_(payload) {
  const keyword = typeof payload.keyword === 'string' ? payload.keyword.trim().toLowerCase() : '';
  const category = typeof payload.category === 'string' ? payload.category.trim().toLowerCase() : '';
  const lowStockOnly = normalizeBooleanString_(payload.lowStockOnly, 'FALSE') === 'TRUE';
  const sort = typeof payload.sort === 'string' ? payload.sort.trim() : 'name_asc';

  const meta = readSheetRows_('products');
  const activeProducts = meta.rows.filter(function(p) {
    return p.isDeleted !== 'TRUE';
  });

  const categories = getProductCategoriesCached_(activeProducts);

  let filtered = activeProducts.filter(function(p) {
    if (category && String(p.category || '').toLowerCase() !== category) {
      return false;
    }
    if (lowStockOnly && Number(p.stock) > Number(p.minStock)) {
      return false;
    }
    if (keyword) {
      const hay = (String(p.name || '') + ' ' + String(p.sku || '') + ' ' + String(p.category || '')).toLowerCase();
      if (hay.indexOf(keyword) === -1) {
        return false;
      }
    }
    return true;
  });

  filtered.sort(function(a, b) {
    switch (sort) {
      case 'name_desc':
        return String(b.name || '').localeCompare(String(a.name || ''));
      case 'stock_asc':
        return Number(a.stock) - Number(b.stock);
      case 'stock_desc':
        return Number(b.stock) - Number(a.stock);
      case 'price_asc':
        return Number(a.sellPrice) - Number(b.sellPrice);
      case 'price_desc':
        return Number(b.sellPrice) - Number(a.sellPrice);
      case 'newest':
        return String(b.createdAt || '').localeCompare(String(a.createdAt || ''));
      case 'oldest':
        return String(a.createdAt || '').localeCompare(String(b.createdAt || ''));
      case 'name_asc':
      default:
        return String(a.name || '').localeCompare(String(b.name || ''));
    }
  });

  const paged = paginateList_(filtered, payload);
  return respond_(true, 'Daftar produk berhasil dimuat', {
    items: paged.items,
    total: paged.total,
    hasMore: paged.hasMore,
    categories: categories
  });
}

// 11. saveProduct
function handleSaveProduct_(payload) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  const clientId = typeof payload.clientId === 'string' ? payload.clientId.trim() : '';
  const sku = typeof payload.sku === 'string' ? payload.sku.trim() : '';
  const name = typeof payload.name === 'string' ? payload.name.trim() : '';
  const category = typeof payload.category === 'string' && payload.category.trim() ? payload.category.trim() : 'Umum';
  const costPrice = parseNumber_(payload.costPrice, 0);
  const sellPrice = parseNumber_(payload.sellPrice, NaN);
  const stock = parseNumber_(payload.stock, 0);
  const minStock = parseNumber_(payload.minStock, 0);
  const unit = typeof payload.unit === 'string' && payload.unit.trim() ? payload.unit.trim() : 'pcs';
  const isActive = normalizeBooleanString_(payload.isActive, 'TRUE');

  if (!name || name.length > 150) {
    return respond_(false, 'Nama produk wajib diisi (maksimal 150 karakter)', { code: 'VALIDATION' });
  }
  if (sku.length > 60 || category.length > 80 || unit.length > 30) {
    return respond_(false, 'Panjang SKU, kategori, atau satuan melebihi batas', { code: 'VALIDATION' });
  }
  if (isNaN(sellPrice) || sellPrice < 0) {
    return respond_(false, 'Harga jual harus berupa angka valid dan tidak negatif', { code: 'VALIDATION' });
  }
  if (costPrice < 0 || stock < 0 || minStock < 0) {
    return respond_(false, 'Harga modal, stok, dan stok minimum tidak boleh negatif', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('products');
    const now = nowTimestamp_();

    if (!id && clientId) {
      const existingByClient = meta.rows.find(function(p) {
        return p.isDeleted !== 'TRUE' && p.clientId === clientId;
      });
      if (existingByClient) {
        return respond_(true, 'Produk sudah tersimpan', {
          product: stripInternalKeys_(existingByClient)
        });
      }
    }

    if (sku) {
      const duplicateSku = meta.rows.find(function(p) {
        return p.isDeleted !== 'TRUE' &&
          p.id !== id &&
          String(p.sku || '').toLowerCase() === sku.toLowerCase();
      });
      if (duplicateSku) {
        return respond_(false, 'SKU/Barcode sudah digunakan produk lain', { code: 'VALIDATION' });
      }
    }

    if (id) {
      const existing = meta.rows.find(function(p) {
        return p.isDeleted !== 'TRUE' && p.id === id;
      });
      if (!existing) {
        return respond_(false, 'Produk tidak ditemukan', { code: 'VALIDATION' });
      }

      if (clientId) existing.clientId = clientId;
      existing.sku = sku;
      existing.name = name;
      existing.category = category;
      existing.costPrice = costPrice;
      existing.sellPrice = sellPrice;
      existing.stock = stock;
      existing.minStock = minStock;
      existing.unit = unit;
      existing.isActive = isActive;
      existing.updatedAt = now;

      updateSingleRow_('products', meta, existing);
      SpreadsheetApp.flush();
      CacheService.getScriptCache().remove(CACHE_KEY_CATEGORIES);

      return respond_(true, 'Produk berhasil diperbarui', {
        product: stripInternalKeys_(existing)
      });
    } else {
      const newProduct = {
        id: nextMasterId_('PRD'),
        clientId: clientId,
        sku: sku,
        name: name,
        category: category,
        costPrice: costPrice,
        sellPrice: sellPrice,
        stock: stock,
        minStock: minStock,
        unit: unit,
        isActive: isActive,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      };

      appendRowsBatch_('products', meta, [newProduct]);
      SpreadsheetApp.flush();
      CacheService.getScriptCache().remove(CACHE_KEY_CATEGORIES);

      return respond_(true, 'Produk baru berhasil ditambahkan', {
        product: newProduct
      });
    }
  });
}

// 12. deleteProduct
function handleDeleteProduct_(payload) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  if (!id) {
    return respond_(false, 'ID produk wajib diisi', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('products');
    const target = meta.rows.find(function(p) {
      return p.isDeleted !== 'TRUE' && p.id === id;
    });
    if (!target) {
      return respond_(false, 'Produk tidak ditemukan', { code: 'VALIDATION' });
    }

    target.isDeleted = 'TRUE';
    target.isActive = 'FALSE';
    target.updatedAt = nowTimestamp_();
    updateSingleRow_('products', meta, target);
    SpreadsheetApp.flush();
    CacheService.getScriptCache().remove(CACHE_KEY_CATEGORIES);

    return respond_(true, 'Produk berhasil dihapus', {
      id: id,
      isDeleted: 'TRUE'
    });
  });
}

// 13. adjustStock
function handleAdjustStock_(payload, authUser) {
  const clientId = typeof payload.clientId === 'string' ? payload.clientId.trim() : '';
  const productId = typeof payload.productId === 'string' ? payload.productId.trim() : '';
  const type = typeof payload.type === 'string' ? payload.type.trim().toUpperCase() : '';
  const rawQty = parseNumber_(payload.qtyChange, NaN);
  const notes = typeof payload.notes === 'string' ? payload.notes.trim() : '';

  if (!productId) {
    return respond_(false, 'ID produk wajib diisi', { code: 'VALIDATION' });
  }
  if (type !== 'IN' && type !== 'OUT' && type !== 'OPNAME') {
    return respond_(false, 'Tipe mutasi stok harus IN, OUT, atau OPNAME', { code: 'VALIDATION' });
  }
  if (isNaN(rawQty)) {
    return respond_(false, 'Jumlah perubahan stok harus berupa angka valid', { code: 'VALIDATION' });
  }
  if (type === 'IN' && rawQty <= 0) {
    return respond_(false, 'Jumlah stok masuk (IN) harus lebih dari 0', { code: 'VALIDATION' });
  }
  if (type === 'OUT' && rawQty === 0) {
    return respond_(false, 'Jumlah stok keluar (OUT) tidak boleh 0', { code: 'VALIDATION' });
  }
  if (notes.length > 300) {
    return respond_(false, 'Catatan maksimal 300 karakter', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const logsMeta = readSheetRows_('stock_logs');
    const productsMeta = readSheetRows_('products');

    if (clientId) {
      const existingLog = logsMeta.rows.find(function(l) {
        return l.isDeleted !== 'TRUE' && l.clientId === clientId;
      });
      if (existingLog) {
        const linkedProd = productsMeta.rows.find(function(p) {
          return p.id === existingLog.productId;
        });
        return respond_(true, 'Mutasi stok sudah tercatat', {
          product: stripInternalKeys_(linkedProd),
          stockLog: stripInternalKeys_(existingLog)
        });
      }
    }

    const product = productsMeta.rows.find(function(p) {
      return p.isDeleted !== 'TRUE' && p.id === productId;
    });
    if (!product) {
      return respond_(false, 'Produk tidak ditemukan', { code: 'VALIDATION' });
    }

    const stockBefore = Number(product.stock) || 0;
    let delta = 0;
    if (type === 'IN') {
      delta = rawQty;
    } else if (type === 'OUT') {
      delta = -Math.abs(rawQty);
    } else {
      delta = rawQty;
    }

    const stockAfter = stockBefore + delta;
    if (stockAfter < 0) {
      return respond_(false, 'Stok tidak mencukupi (tersedia: ' + stockBefore + ')', { code: 'VALIDATION' });
    }

    const now = nowTimestamp_();
    product.stock = stockAfter;
    product.updatedAt = now;

    const newLog = {
      id: nextDailyId_('STK'),
      clientId: clientId,
      productId: product.id,
      productName: product.name,
      type: type,
      qtyChange: delta,
      stockBefore: stockBefore,
      stockAfter: stockAfter,
      referenceId: '',
      notes: notes,
      createdBy: authUser.username,
      createdAt: now,
      updatedAt: now,
      isDeleted: 'FALSE'
    };

    updateSingleRow_('products', productsMeta, product);
    appendRowsBatch_('stock_logs', logsMeta, [newLog]);
    SpreadsheetApp.flush();

    return respond_(true, 'Stok berhasil disesuaikan', {
      product: stripInternalKeys_(product),
      stockLog: newLog
    });
  });
}

// 14. getStockLogs
function handleGetStockLogs_(payload) {
  const productId = typeof payload.productId === 'string' ? payload.productId.trim() : '';
  const type = typeof payload.type === 'string' ? payload.type.trim().toUpperCase() : '';
  const dateFromComp = parseDateComparable_(payload.dateFrom);
  const dateToComp = parseDateComparable_(payload.dateTo);

  const meta = readSheetRows_('stock_logs');
  const filtered = meta.rows.filter(function(l) {
    if (l.isDeleted === 'TRUE') return false;
    if (productId && l.productId !== productId) return false;
    if (type && String(l.type || '').toUpperCase() !== type) return false;
    if (dateFromComp || dateToComp) {
      const logComp = parseDateComparable_(String(l.createdAt || '').split('T')[0]);
      if (dateFromComp && logComp && logComp < dateFromComp) return false;
      if (dateToComp && logComp && logComp > dateToComp) return false;
    }
    return true;
  });

  filtered.sort(function(a, b) {
    const cmp = String(b.createdAt || '').localeCompare(String(a.createdAt || ''));
    return cmp !== 0 ? cmp : String(b.id || '').localeCompare(String(a.id || ''));
  });

  const paged = paginateList_(filtered, payload);
  return respond_(true, 'Riwayat mutasi stok berhasil dimuat', paged);
}

// 15. getCustomers
function handleGetCustomers_(payload) {
  const keyword = typeof payload.keyword === 'string' ? payload.keyword.trim().toLowerCase() : '';

  const meta = readSheetRows_('customers');
  const filtered = meta.rows.filter(function(c) {
    if (c.isDeleted === 'TRUE') return false;
    if (keyword) {
      const hay = (String(c.name || '') + ' ' + String(c.phone || '') + ' ' + String(c.notes || '')).toLowerCase();
      if (hay.indexOf(keyword) === -1) return false;
    }
    return true;
  });

  filtered.sort(function(a, b) {
    return String(a.name || '').localeCompare(String(b.name || ''));
  });

  const paged = paginateList_(filtered, payload);
  return respond_(true, 'Daftar pelanggan berhasil dimuat', paged);
}

// 16. saveCustomer
function handleSaveCustomer_(payload) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  const clientId = typeof payload.clientId === 'string' ? payload.clientId.trim() : '';
  const name = typeof payload.name === 'string' ? payload.name.trim() : '';
  const phone = typeof payload.phone === 'string' ? payload.phone.trim() : '';
  const notes = typeof payload.notes === 'string' ? payload.notes.trim() : '';

  if (!name || name.length > 120) {
    return respond_(false, 'Nama pelanggan wajib diisi (maksimal 120 karakter)', { code: 'VALIDATION' });
  }
  if (phone.length > 30 || notes.length > 300) {
    return respond_(false, 'Panjang nomor telepon atau catatan melebihi batas', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('customers');
    const now = nowTimestamp_();

    if (!id && clientId) {
      const existingByClient = meta.rows.find(function(c) {
        return c.isDeleted !== 'TRUE' && c.clientId === clientId;
      });
      if (existingByClient) {
        return respond_(true, 'Data pelanggan sudah tersimpan', {
          customer: stripInternalKeys_(existingByClient)
        });
      }
    }

    if (id) {
      const existing = meta.rows.find(function(c) {
        return c.isDeleted !== 'TRUE' && c.id === id;
      });
      if (!existing) {
        return respond_(false, 'Pelanggan tidak ditemukan', { code: 'VALIDATION' });
      }

      if (clientId) existing.clientId = clientId;
      existing.name = name;
      existing.phone = phone;
      existing.notes = notes;
      existing.updatedAt = now;

      updateSingleRow_('customers', meta, existing);
      SpreadsheetApp.flush();

      return respond_(true, 'Data pelanggan berhasil diperbarui', {
        customer: stripInternalKeys_(existing)
      });
    } else {
      const newCustomer = {
        id: nextMasterId_('CST'),
        clientId: clientId,
        name: name,
        phone: phone,
        points: 0,
        totalSpent: 0,
        notes: notes,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      };

      appendRowsBatch_('customers', meta, [newCustomer]);
      SpreadsheetApp.flush();

      return respond_(true, 'Pelanggan baru berhasil ditambahkan', {
        customer: newCustomer
      });
    }
  });
}

// 17. deleteCustomer
function handleDeleteCustomer_(payload) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  if (!id) {
    return respond_(false, 'ID pelanggan wajib diisi', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('customers');
    const target = meta.rows.find(function(c) {
      return c.isDeleted !== 'TRUE' && c.id === id;
    });
    if (!target) {
      return respond_(false, 'Pelanggan tidak ditemukan', { code: 'VALIDATION' });
    }

    target.isDeleted = 'TRUE';
    target.updatedAt = nowTimestamp_();
    updateSingleRow_('customers', meta, target);
    SpreadsheetApp.flush();

    return respond_(true, 'Pelanggan berhasil dihapus', {
      id: id,
      isDeleted: 'TRUE'
    });
  });
}

function isTransactionInShift_(t, shift) {
  if (!t || !shift || t.isDeleted === 'TRUE' || t.status !== 'COMPLETED') return false;
  const txShiftId = String(t.shiftId || '').trim();
  const sId = String(shift.id || '').trim();
  const sClientId = String(shift.clientId || '').trim();
  const matchesId = (txShiftId && sId && txShiftId === sId) ||
    (txShiftId && sClientId && (txShiftId === sClientId || txShiftId === ('SHIFT-' + sClientId)));
  if (!matchesId) return false;
  if (shift.openedAt && t.createdAt && txShiftId === sId && String(t.createdAt) < String(shift.openedAt)) {
    return false;
  }
  return true;
}

function enrichShiftWithSales_(shiftObj, trxRows) {
  const clean = stripInternalKeys_(shiftObj);
  if (!clean) return null;

  let transactionCount = 0;
  let totalSales = 0;
  let cashSales = 0;
  let nonCashSales = 0;

  (trxRows || []).forEach(function(t) {
    if (!isTransactionInShift_(t, clean)) return;
    const gt = Number(t.grandTotal) || 0;
    transactionCount += 1;
    totalSales += gt;
    if (String(t.paymentMethod || '').toUpperCase() === 'TUNAI') {
      cashSales += gt;
    } else {
      nonCashSales += gt;
    }
  });

  clean.transactionCount = transactionCount;
  clean.cashSales = cashSales;
  clean.nonCashSales = nonCashSales;
  clean.cashierName = clean.cashierName || clean.cashierUsername || '';

  if (clean.status === 'OPEN' || (transactionCount > 0 && Number(clean.totalSales) === 0)) {
    clean.totalSales = totalSales;
    clean.expectedCash = (Number(clean.openingCash) || 0) + cashSales;
  }

  return clean;
}

// 18. getActiveShift
function handleGetActiveShift_(payload, authUser) {
  const meta = readSheetRows_('shifts');
  const activeShift = meta.rows.find(function(s) {
    return s.isDeleted !== 'TRUE' &&
      s.cashierUsername === authUser.username &&
      s.status === 'OPEN';
  });

  if (!activeShift) {
    return respond_(true, 'Status shift aktif berhasil dimuat', {
      shift: null
    });
  }

  const trxMeta = readSheetRows_('transactions');
  return respond_(true, 'Status shift aktif berhasil dimuat', {
    shift: enrichShiftWithSales_(activeShift, trxMeta.rows)
  });
}

// 19. openShift
function handleOpenShift_(payload, authUser) {
  const clientId = typeof payload.clientId === 'string' ? payload.clientId.trim() : '';
  const openingCash = parseNumber_(payload.openingCash, NaN);
  const notes = typeof payload.notes === 'string' ? payload.notes.trim() : '';

  if (isNaN(openingCash) || openingCash < 0) {
    return respond_(false, 'Modal awal kas (openingCash) harus angka tidak negatif', { code: 'VALIDATION' });
  }
  if (notes.length > 300) {
    return respond_(false, 'Catatan maksimal 300 karakter', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('shifts');

    if (clientId) {
      const existingByClient = meta.rows.find(function(s) {
        return s.isDeleted !== 'TRUE' && s.clientId === clientId;
      });
      if (existingByClient) {
        const trxMeta = readSheetRows_('transactions');
        return respond_(true, 'Shift sudah dibuka sebelumnya', {
          shift: enrichShiftWithSales_(existingByClient, trxMeta.rows)
        });
      }
    }

    const alreadyOpen = meta.rows.find(function(s) {
      return s.isDeleted !== 'TRUE' &&
        s.cashierUsername === authUser.username &&
        s.status === 'OPEN';
    });
    if (alreadyOpen) {
      return respond_(false, 'Anda masih memiliki shift berstatus OPEN (' + alreadyOpen.id + ')', { code: 'VALIDATION' });
    }

    const now = nowTimestamp_();
    const newShift = {
      id: nextDailyId_('SHF'),
      clientId: clientId,
      cashierUsername: authUser.username,
      openedAt: now,
      closedAt: '',
      openingCash: openingCash,
      expectedCash: openingCash,
      actualCash: 0,
      cashDifference: 0,
      totalSales: 0,
      cashSales: 0,
      nonCashSales: 0,
      transactionCount: 0,
      status: 'OPEN',
      notes: notes,
      createdAt: now,
      updatedAt: now,
      isDeleted: 'FALSE'
    };

    appendRowsBatch_('shifts', meta, [newShift]);
    SpreadsheetApp.flush();

    return respond_(true, 'Shift kasir berhasil dibuka', {
      shift: newShift
    });
  });
}

// 20. closeShift
function handleCloseShift_(payload, authUser) {
  const shiftId = typeof payload.shiftId === 'string' ? payload.shiftId.trim() : '';
  const shiftClientId = typeof payload.shiftClientId === 'string' ? payload.shiftClientId.trim() : '';
  const actualCash = parseNumber_(payload.actualCash, NaN);
  const notes = typeof payload.notes === 'string' ? payload.notes.trim() : '';

  if (!shiftId) {
    return respond_(false, 'ID shift wajib diisi', { code: 'VALIDATION' });
  }
  if (isNaN(actualCash) || actualCash < 0) {
    return respond_(false, 'Kas aktual (actualCash) harus angka tidak negatif', { code: 'VALIDATION' });
  }
  if (notes.length > 300) {
    return respond_(false, 'Catatan maksimal 300 karakter', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const shiftsMeta = readSheetRows_('shifts');
    let shift = null;

    if (shiftClientId) {
      shift = shiftsMeta.rows.find(function(s) {
        return s.isDeleted !== 'TRUE' && s.clientId === shiftClientId && s.id === shiftId;
      });
    }
    if (!shift) {
      shift = shiftsMeta.rows.find(function(s) {
        return s.isDeleted !== 'TRUE' &&
          s.id === shiftId &&
          s.status === 'OPEN' &&
          s.cashierUsername === authUser.username;
      });
    }
    if (!shift && authUser.role === 'admin') {
      shift = shiftsMeta.rows.find(function(s) {
        return s.isDeleted !== 'TRUE' &&
          s.id === shiftId &&
          s.status === 'OPEN';
      });
    }
    if (!shift) {
      for (let i = shiftsMeta.rows.length - 1; i >= 0; i--) {
        const s = shiftsMeta.rows[i];
        if (s.isDeleted !== 'TRUE' && s.id === shiftId) {
          shift = s;
          break;
        }
      }
    }

    if (!shift) {
      return respond_(false, 'Shift tidak ditemukan', { code: 'VALIDATION' });
    }
    if (authUser.role !== 'admin' && shift.cashierUsername !== authUser.username) {
      return respond_(false, 'Anda tidak memiliki izin menutup shift ini', { code: 'FORBIDDEN' });
    }
    if (shift.status !== 'OPEN') {
      return respond_(false, 'Shift ini sudah berstatus CLOSED', { code: 'VALIDATION' });
    }

    const trxMeta = readSheetRows_('transactions');
    let transactionCount = 0;
    let cashSalesTotal = 0;
    let nonCashSalesTotal = 0;
    let totalSales = 0;

    trxMeta.rows.forEach(function(t) {
      if (!isTransactionInShift_(t, shift)) return;
      const gt = Number(t.grandTotal) || 0;
      transactionCount += 1;
      totalSales += gt;
      if (String(t.paymentMethod || '').toUpperCase() === 'TUNAI') {
        cashSalesTotal += gt;
      } else {
        nonCashSalesTotal += gt;
      }
    });

    const expectedCash = (Number(shift.openingCash) || 0) + cashSalesTotal;
    const cashDifference = actualCash - expectedCash;
    const now = nowTimestamp_();

    shift.closedAt = now;
    shift.expectedCash = expectedCash;
    shift.actualCash = actualCash;
    shift.cashDifference = cashDifference;
    shift.totalSales = totalSales;
    shift.status = 'CLOSED';
    if (notes) {
      shift.notes = notes;
    }
    shift.updatedAt = now;

    updateSingleRow_('shifts', shiftsMeta, shift);
    SpreadsheetApp.flush();

    const closedShift = stripInternalKeys_(shift);
    closedShift.transactionCount = transactionCount;
    closedShift.cashSales = cashSalesTotal;
    closedShift.nonCashSales = nonCashSalesTotal;
    closedShift.cashierName = closedShift.cashierName || closedShift.cashierUsername || '';

    return respond_(true, 'Shift berhasil ditutup', {
      shift: closedShift
    });
  });
}

// 21. getShifts
function handleGetShifts_(payload, authUser) {
  const meta = readSheetRows_('shifts');
  const filtered = meta.rows.filter(function(s) {
    if (s.isDeleted === 'TRUE') return false;
    if (authUser.role !== 'admin' && s.cashierUsername !== authUser.username) {
      return false;
    }
    return true;
  });

  filtered.sort(function(a, b) {
    const cmp = String(b.openedAt || '').localeCompare(String(a.openedAt || ''));
    return cmp !== 0 ? cmp : String(b.id || '').localeCompare(String(a.id || ''));
  });

  const paged = paginateList_(filtered, payload);
  if (paged.items.length > 0) {
    const trxMeta = readSheetRows_('transactions');
    paged.items = paged.items.map(function(s) {
      return enrichShiftWithSales_(s, trxMeta.rows);
    });
  }
  return respond_(true, 'Riwayat shift berhasil dimuat', paged);
}

// 22. createTransaction
function handleCreateTransaction_(payload, authUser) {
  const clientId = typeof payload.clientId === 'string' ? payload.clientId.trim() : '';
  const requestedShiftId = typeof payload.shiftId === 'string' ? payload.shiftId.trim() : '';
  const customerId = typeof payload.customerId === 'string' ? payload.customerId.trim() : '';
  const rawCustomerName = typeof payload.customerName === 'string' ? payload.customerName.trim() : '';
  const items = Array.isArray(payload.items) ? payload.items : [];
  const discountAmount = parseNumber_(payload.discountAmount, 0);
  const taxAmount = parseNumber_(payload.taxAmount, 0);
  const paymentMethod = typeof payload.paymentMethod === 'string' ? payload.paymentMethod.trim().toUpperCase() : '';
  const amountPaid = parseNumber_(payload.amountPaid, 0);
  const notes = typeof payload.notes === 'string' ? payload.notes.trim() : '';

  const validMethods = { TUNAI: true, QRIS: true, TRANSFER: true, DEBIT: true };

  if (items.length === 0 || items.length > 200) {
    return respond_(false, 'Daftar item transaksi wajib diisi (1-200 item)', { code: 'VALIDATION' });
  }
  if (!validMethods[paymentMethod]) {
    return respond_(false, 'Metode pembayaran harus TUNAI, QRIS, TRANSFER, atau DEBIT', { code: 'VALIDATION' });
  }
  if (discountAmount < 0 || taxAmount < 0 || amountPaid < 0) {
    return respond_(false, 'Diskon, pajak, dan jumlah bayar tidak boleh negatif', { code: 'VALIDATION' });
  }
  if (notes.length > 300) {
    return respond_(false, 'Catatan maksimal 300 karakter', { code: 'VALIDATION' });
  }

  for (let i = 0; i < items.length; i++) {
    const it = items[i];
    if (!it || typeof it !== 'object' || typeof it.productId !== 'string' || !it.productId.trim()) {
      return respond_(false, 'Item ke-' + (i + 1) + ' tidak memiliki productId valid', { code: 'VALIDATION' });
    }
    const qty = parseNumber_(it.qty, NaN);
    if (isNaN(qty) || qty <= 0) {
      return respond_(false, 'Qty item ke-' + (i + 1) + ' harus lebih dari 0', { code: 'VALIDATION' });
    }
  }

  return withWriteLock_(function() {
    const trxMeta = readSheetRows_('transactions');
    const productsMeta = readSheetRows_('products');
    const customersMeta = readSheetRows_('customers');

    // Idempotency check by clientId
    if (clientId) {
      const existingTrx = trxMeta.rows.find(function(t) {
        return t.isDeleted !== 'TRUE' && t.clientId === clientId;
      });
      if (existingTrx) {
        let existingItems = [];
        try {
          existingItems = JSON.parse(existingTrx.itemsJson || '[]');
        } catch (e) {
          existingItems = [];
        }
        const prodIdSet = {};
        existingItems.forEach(function(item) {
          if (item && item.productId) prodIdSet[item.productId] = true;
        });
        const relatedProducts = productsMeta.rows
          .filter(function(p) { return prodIdSet[p.id]; })
          .map(stripInternalKeys_);
        const relatedCustomer = existingTrx.customerId
          ? stripInternalKeys_(customersMeta.rows.find(function(c) { return c.id === existingTrx.customerId; }))
          : null;

        return respond_(true, 'Transaksi sudah tersimpan sebelumnya', {
          transaction: stripInternalKeys_(existingTrx),
          updatedProducts: relatedProducts,
          updatedCustomer: relatedCustomer
        });
      }
    }

    // Build active product lookup map
    const productById = {};
    productsMeta.rows.forEach(function(p) {
      if (p.isDeleted !== 'TRUE') {
        productById[p.id] = p;
      }
    });

    // Aggregate requested qty per productId to verify stock accurately
    const requestedQtyMap = {};
    items.forEach(function(it) {
      const pid = it.productId.trim();
      requestedQtyMap[pid] = (requestedQtyMap[pid] || 0) + parseNumber_(it.qty, 0);
    });

    const pids = Object.keys(requestedQtyMap);
    for (let i = 0; i < pids.length; i++) {
      const pid = pids[i];
      const prod = productById[pid];
      if (!prod) {
        return respond_(false, 'Produk dengan ID ' + pid + ' tidak ditemukan', { code: 'VALIDATION' });
      }
      if ((Number(prod.stock) || 0) < requestedQtyMap[pid]) {
        return respond_(false, 'Stok produk "' + prod.name + '" tidak mencukupi (tersedia: ' + prod.stock + ')', { code: 'VALIDATION' });
      }
    }

    // Resolve shiftId (use requested if provided, otherwise attach cashier's active OPEN shift if any)
    let resolvedShiftId = requestedShiftId;
    if (!resolvedShiftId) {
      const shiftsMeta = readSheetRows_('shifts');
      const openShift = shiftsMeta.rows.find(function(s) {
        return s.isDeleted !== 'TRUE' &&
          s.cashierUsername === authUser.username &&
          s.status === 'OPEN';
      });
      if (openShift) {
        resolvedShiftId = openShift.id;
      }
    }

    // Resolve customer if customerId provided
    let targetCustomer = null;
    let resolvedCustomerName = rawCustomerName;
    if (customerId) {
      targetCustomer = customersMeta.rows.find(function(c) {
        return c.isDeleted !== 'TRUE' && c.id === customerId;
      });
      if (!targetCustomer) {
        return respond_(false, 'Pelanggan dengan ID ' + customerId + ' tidak ditemukan', { code: 'VALIDATION' });
      }
      resolvedCustomerName = targetCustomer.name;
    }

    // Compute normalized items, totals, stock updates, and stock logs
    const now = nowTimestamp_();
    const trxId = nextDailyId_('TRX');
    const stockLogsMeta = readSheetRows_('stock_logs');

    let subtotal = 0;
    let totalCost = 0;
    const normalizedItems = [];
    const newStockLogs = [];
    const touchedProductIds = {};

    items.forEach(function(it) {
      const pid = it.productId.trim();
      const prod = productById[pid];
      const qty = parseNumber_(it.qty, 0);
      const unitSellPrice = (it.sellPrice !== undefined && it.sellPrice !== null && it.sellPrice !== '')
        ? Math.max(0, parseNumber_(it.sellPrice, Number(prod.sellPrice) || 0))
        : (Number(prod.sellPrice) || 0);
      const unitCostPrice = Number(prod.costPrice) || 0;
      const lineSubtotal = unitSellPrice * qty;
      const lineCost = unitCostPrice * qty;

      subtotal += lineSubtotal;
      totalCost += lineCost;

      const stockBefore = Number(prod.stock) || 0;
      const stockAfter = stockBefore - qty;
      prod.stock = stockAfter;
      prod.updatedAt = now;
      touchedProductIds[pid] = true;

      normalizedItems.push({
        productId: prod.id,
        sku: prod.sku,
        name: prod.name,
        qty: qty,
        costPrice: unitCostPrice,
        sellPrice: unitSellPrice,
        subtotal: lineSubtotal
      });

      newStockLogs.push({
        id: nextDailyId_('STK'),
        clientId: clientId ? (clientId + '-' + prod.id) : '',
        productId: prod.id,
        productName: prod.name,
        type: 'SALE',
        qtyChange: -qty,
        stockBefore: stockBefore,
        stockAfter: stockAfter,
        referenceId: trxId,
        notes: 'Penjualan ' + trxId,
        createdBy: authUser.username,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      });
    });

    const grandTotal = Math.max(0, subtotal - discountAmount + taxAmount);
    if (paymentMethod === 'TUNAI' && amountPaid < grandTotal) {
      return respond_(false, 'Jumlah bayar tunai kurang dari total transaksi', { code: 'VALIDATION' });
    }
    const changeAmount = paymentMethod === 'TUNAI' ? Math.max(0, amountPaid - grandTotal) : 0;

    // Persist updated product stocks in a single batch write
    const updatedProductsList = [];
    if (productsMeta.rows.length > 0) {
      const fullProductsMatrix = productsMeta.rows.map(function(p) {
        if (touchedProductIds[p.id]) {
          updatedProductsList.push(stripInternalKeys_(p));
        }
        return buildSheetRowArray_('products', productsMeta.colMap, productsMeta.numCols, p);
      });
      productsMeta.sheet.getRange(2, 1, fullProductsMatrix.length, productsMeta.numCols).setValues(fullProductsMatrix);
    }

    // Append stock_logs batch
    appendRowsBatch_('stock_logs', stockLogsMeta, newStockLogs);

    // Update customer points & totalSpent
    let updatedCustomerObj = null;
    if (targetCustomer) {
      const settings = getStoreSettingsCached_();
      const pointsPerAmount = Number(settings.pointsPerAmount) || 0;
      const earnedPoints = pointsPerAmount > 0 ? Math.floor(grandTotal / pointsPerAmount) : 0;

      targetCustomer.points = (Number(targetCustomer.points) || 0) + earnedPoints;
      targetCustomer.totalSpent = (Number(targetCustomer.totalSpent) || 0) + grandTotal;
      targetCustomer.updatedAt = now;

      updateSingleRow_('customers', customersMeta, targetCustomer);
      updatedCustomerObj = stripInternalKeys_(targetCustomer);
    }

    // Append transaction row
    const newTransaction = {
      id: trxId,
      clientId: clientId,
      trxDate: todayBusinessDate_(),
      shiftId: resolvedShiftId,
      cashierUsername: authUser.username,
      customerId: customerId,
      customerName: resolvedCustomerName,
      itemsJson: JSON.stringify(normalizedItems),
      subtotal: subtotal,
      discountAmount: discountAmount,
      taxAmount: taxAmount,
      grandTotal: grandTotal,
      totalCost: totalCost,
      paymentMethod: paymentMethod,
      amountPaid: amountPaid,
      changeAmount: changeAmount,
      status: 'COMPLETED',
      voidReason: '',
      notes: notes,
      createdAt: now,
      updatedAt: now,
      isDeleted: 'FALSE'
    };

    appendRowsBatch_('transactions', trxMeta, [newTransaction]);
    SpreadsheetApp.flush();

    return respond_(true, 'Transaksi berhasil dicatat', {
      transaction: newTransaction,
      updatedProducts: updatedProductsList,
      updatedCustomer: updatedCustomerObj
    });
  });
}

// 23. getTransactions
function handleGetTransactions_(payload) {
  const keyword = typeof payload.keyword === 'string' ? payload.keyword.trim().toLowerCase() : '';
  const status = typeof payload.status === 'string' ? payload.status.trim().toUpperCase() : '';
  const shiftId = typeof payload.shiftId === 'string' ? payload.shiftId.trim() : '';
  const shiftClientId = typeof payload.shiftClientId === 'string' ? payload.shiftClientId.trim() : '';
  const dateFromComp = parseDateComparable_(payload.dateFrom);
  const dateToComp = parseDateComparable_(payload.dateTo);

  const meta = readSheetRows_('transactions');
  const filtered = meta.rows.filter(function(t) {
    if (t.isDeleted === 'TRUE') return false;
    if (status && String(t.status || '').toUpperCase() !== status) return false;

    if (shiftId || shiftClientId) {
      const txShiftId = String(t.shiftId || '').trim();
      const matchesShift = (shiftId && txShiftId === shiftId) ||
        (shiftClientId && (txShiftId === shiftClientId || txShiftId === ('SHIFT-' + shiftClientId)));
      if (!matchesShift) return false;
    }

    if (dateFromComp || dateToComp) {
      const trxComp = parseDateComparable_(t.trxDate) || parseDateComparable_(t.createdAt);
      if (dateFromComp && trxComp && trxComp < dateFromComp) return false;
      if (dateToComp && trxComp && trxComp > dateToComp) return false;
    }

    if (keyword) {
      const hay = (
        String(t.id || '') + ' ' +
        String(t.customerName || '') + ' ' +
        String(t.cashierUsername || '') + ' ' +
        String(t.paymentMethod || '') + ' ' +
        String(t.notes || '')
      ).toLowerCase();
      if (hay.indexOf(keyword) === -1) return false;
    }

    return true;
  });

  filtered.sort(function(a, b) {
    const cmp = String(b.createdAt || '').localeCompare(String(a.createdAt || ''));
    return cmp !== 0 ? cmp : String(b.id || '').localeCompare(String(a.id || ''));
  });

  const paged = paginateList_(filtered, payload);
  paged.items = paged.items.map(function(t) {
    if (!Array.isArray(t.items) && t.itemsJson) {
      try {
        t.items = JSON.parse(t.itemsJson);
      } catch (e) {
        t.items = [];
      }
    }
    t.cashierName = t.cashierName || t.cashierUsername || '';
    t.invoiceNumber = t.invoiceNumber || t.id || '';
    return t;
  });
  return respond_(true, 'Riwayat transaksi berhasil dimuat', paged);
}

// 24. voidTransaction
function handleVoidTransaction_(payload, authUser) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  const voidReason = typeof payload.voidReason === 'string' ? payload.voidReason.trim() : '';

  if (!id) {
    return respond_(false, 'ID transaksi wajib diisi', { code: 'VALIDATION' });
  }
  if (!voidReason || voidReason.length > 300) {
    return respond_(false, 'Alasan void wajib diisi (maksimal 300 karakter)', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const trxMeta = readSheetRows_('transactions');
    const trx = trxMeta.rows.find(function(t) {
      return t.isDeleted !== 'TRUE' && t.id === id;
    });

    if (!trx) {
      return respond_(false, 'Transaksi tidak ditemukan', { code: 'VALIDATION' });
    }
    if (trx.status === 'VOID') {
      return respond_(false, 'Transaksi ini sudah dibatalkan (VOID)', { code: 'VALIDATION' });
    }

    const now = nowTimestamp_();
    const productsMeta = readSheetRows_('products');
    const stockLogsMeta = readSheetRows_('stock_logs');

    const productById = {};
    productsMeta.rows.forEach(function(p) {
      productById[p.id] = p;
    });

    let items = [];
    try {
      items = JSON.parse(trx.itemsJson || '[]');
    } catch (e) {
      items = [];
    }

    const voidLogs = [];
    let hasProductChanges = false;

    items.forEach(function(it) {
      if (!it || !it.productId) return;
      const prod = productById[it.productId];
      if (!prod) return;

      const qty = parseNumber_(it.qty, 0);
      if (qty <= 0) return;

      const stockBefore = Number(prod.stock) || 0;
      const stockAfter = stockBefore + qty;
      prod.stock = stockAfter;
      prod.updatedAt = now;
      hasProductChanges = true;

      voidLogs.push({
        id: nextDailyId_('STK'),
        clientId: '',
        productId: prod.id,
        productName: prod.name,
        type: 'VOID',
        qtyChange: qty,
        stockBefore: stockBefore,
        stockAfter: stockAfter,
        referenceId: trx.id,
        notes: 'Void transaksi ' + trx.id + ': ' + voidReason,
        createdBy: authUser.username,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      });
    });

    if (hasProductChanges && productsMeta.rows.length > 0) {
      const fullProductsMatrix = productsMeta.rows.map(function(p) {
        return buildSheetRowArray_('products', productsMeta.colMap, productsMeta.numCols, p);
      });
      productsMeta.sheet.getRange(2, 1, fullProductsMatrix.length, productsMeta.numCols).setValues(fullProductsMatrix);
    }

    if (voidLogs.length > 0) {
      appendRowsBatch_('stock_logs', stockLogsMeta, voidLogs);
    }

    if (trx.customerId) {
      const customersMeta = readSheetRows_('customers');
      const customer = customersMeta.rows.find(function(c) {
        return c.id === trx.customerId;
      });
      if (customer) {
        const settings = getStoreSettingsCached_();
        const pointsPerAmount = Number(settings.pointsPerAmount) || 0;
        const grandTotal = Number(trx.grandTotal) || 0;
        const deductedPoints = pointsPerAmount > 0 ? Math.floor(grandTotal / pointsPerAmount) : 0;

        customer.points = Math.max(0, (Number(customer.points) || 0) - deductedPoints);
        customer.totalSpent = Math.max(0, (Number(customer.totalSpent) || 0) - grandTotal);
        customer.updatedAt = now;

        updateSingleRow_('customers', customersMeta, customer);
      }
    }

    trx.status = 'VOID';
    trx.voidReason = voidReason;
    trx.updatedAt = now;
    updateSingleRow_('transactions', trxMeta, trx);

    SpreadsheetApp.flush();

    return respond_(true, 'Transaksi berhasil dibatalkan (VOID)', {
      transaction: stripInternalKeys_(trx)
    });
  });
}

// 25. getExpenses
function handleGetExpenses_(payload) {
  const keyword = typeof payload.keyword === 'string' ? payload.keyword.trim().toLowerCase() : '';
  const dateFromComp = parseDateComparable_(payload.dateFrom);
  const dateToComp = parseDateComparable_(payload.dateTo);

  const meta = readSheetRows_('expenses');
  const filtered = meta.rows.filter(function(ex) {
    if (ex.isDeleted === 'TRUE') return false;

    if (dateFromComp || dateToComp) {
      const expComp = parseDateComparable_(ex.expenseDate) || parseDateComparable_(ex.createdAt);
      if (dateFromComp && expComp && expComp < dateFromComp) return false;
      if (dateToComp && expComp && expComp > dateToComp) return false;
    }

    if (keyword) {
      const hay = (
        String(ex.id || '') + ' ' +
        String(ex.category || '') + ' ' +
        String(ex.description || '') + ' ' +
        String(ex.createdBy || '')
      ).toLowerCase();
      if (hay.indexOf(keyword) === -1) return false;
    }

    return true;
  });

  filtered.sort(function(a, b) {
    const dCmp = parseDateComparable_(b.expenseDate).localeCompare(parseDateComparable_(a.expenseDate));
    if (dCmp !== 0) return dCmp;
    return String(b.createdAt || '').localeCompare(String(a.createdAt || ''));
  });

  const paged = paginateList_(filtered, payload);
  return respond_(true, 'Daftar pengeluaran berhasil dimuat', paged);
}

// 26. saveExpense
function handleSaveExpense_(payload, authUser) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  const clientId = typeof payload.clientId === 'string' ? payload.clientId.trim() : '';
  const normalizedDate = normalizeBusinessDate_(payload.expenseDate);
  const category = typeof payload.category === 'string' ? payload.category.trim() : '';
  const description = typeof payload.description === 'string' ? payload.description.trim() : '';
  const amount = parseNumber_(payload.amount, NaN);

  if (!normalizedDate) {
    return respond_(false, 'Format tanggal pengeluaran harus dd/MM/yyyy atau yyyy-MM-dd', { code: 'VALIDATION' });
  }
  if (!category || category.length > 80) {
    return respond_(false, 'Kategori pengeluaran wajib diisi (maksimal 80 karakter)', { code: 'VALIDATION' });
  }
  if (!description || description.length > 300) {
    return respond_(false, 'Deskripsi pengeluaran wajib diisi (maksimal 300 karakter)', { code: 'VALIDATION' });
  }
  if (isNaN(amount) || amount <= 0) {
    return respond_(false, 'Nominal pengeluaran harus lebih dari 0', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('expenses');
    const now = nowTimestamp_();

    if (!id && clientId) {
      const existingByClient = meta.rows.find(function(ex) {
        return ex.isDeleted !== 'TRUE' && ex.clientId === clientId;
      });
      if (existingByClient) {
        return respond_(true, 'Pengeluaran sudah tersimpan', {
          expense: stripInternalKeys_(existingByClient)
        });
      }
    }

    if (id) {
      const existing = meta.rows.find(function(ex) {
        return ex.isDeleted !== 'TRUE' && ex.id === id;
      });
      if (!existing) {
        return respond_(false, 'Data pengeluaran tidak ditemukan', { code: 'VALIDATION' });
      }
      if (authUser.role !== 'admin' && existing.createdBy !== authUser.username) {
        return respond_(false, 'Anda tidak memiliki izin mengubah pengeluaran ini', { code: 'FORBIDDEN' });
      }

      if (clientId) existing.clientId = clientId;
      existing.expenseDate = normalizedDate;
      existing.category = category;
      existing.description = description;
      existing.amount = amount;
      existing.updatedAt = now;

      updateSingleRow_('expenses', meta, existing);
      SpreadsheetApp.flush();

      return respond_(true, 'Pengeluaran berhasil diperbarui', {
        expense: stripInternalKeys_(existing)
      });
    } else {
      const newExpense = {
        id: nextDailyId_('EXP'),
        clientId: clientId,
        expenseDate: normalizedDate,
        category: category,
        description: description,
        amount: amount,
        createdBy: authUser.username,
        createdAt: now,
        updatedAt: now,
        isDeleted: 'FALSE'
      };

      appendRowsBatch_('expenses', meta, [newExpense]);
      SpreadsheetApp.flush();

      return respond_(true, 'Pengeluaran berhasil dicatat', {
        expense: newExpense
      });
    }
  });
}

// 27. deleteExpense
function handleDeleteExpense_(payload) {
  const id = typeof payload.id === 'string' ? payload.id.trim() : '';
  if (!id) {
    return respond_(false, 'ID pengeluaran wajib diisi', { code: 'VALIDATION' });
  }

  return withWriteLock_(function() {
    const meta = readSheetRows_('expenses');
    const target = meta.rows.find(function(ex) {
      return ex.isDeleted !== 'TRUE' && ex.id === id;
    });
    if (!target) {
      return respond_(false, 'Data pengeluaran tidak ditemukan', { code: 'VALIDATION' });
    }

    target.isDeleted = 'TRUE';
    target.updatedAt = nowTimestamp_();
    updateSingleRow_('expenses', meta, target);
    SpreadsheetApp.flush();

    return respond_(true, 'Pengeluaran berhasil dihapus', {
      id: id,
      isDeleted: 'TRUE'
    });
  });
}

// 28. getDashboardSummary
function handleGetDashboardSummary_(payload, authUser) {
  const dateFromComp = parseDateComparable_(payload.dateFrom);
  const dateToComp = parseDateComparable_(payload.dateTo);

  const trxMeta = readSheetRows_('transactions');
  const expMeta = readSheetRows_('expenses');
  const prodMeta = readSheetRows_('products');

  let totalRevenue = 0;
  let totalCost = 0;
  let transactionCount = 0;

  const paymentBreakdown = {
    TUNAI: 0,
    QRIS: 0,
    TRANSFER: 0,
    DEBIT: 0
  };

  const productSalesMap = {};

  trxMeta.rows.forEach(function(t) {
    if (t.isDeleted === 'TRUE' || t.status !== 'COMPLETED') return;

    if (dateFromComp || dateToComp) {
      const trxComp = parseDateComparable_(t.trxDate) || parseDateComparable_(t.createdAt);
      if (dateFromComp && trxComp && trxComp < dateFromComp) return;
      if (dateToComp && trxComp && trxComp > dateToComp) return;
    }

    const gt = Number(t.grandTotal) || 0;
    const tc = Number(t.totalCost) || 0;
    totalRevenue += gt;
    totalCost += tc;
    transactionCount += 1;

    const pm = String(t.paymentMethod || '').toUpperCase();
    if (Object.prototype.hasOwnProperty.call(paymentBreakdown, pm)) {
      paymentBreakdown[pm] += gt;
    } else if (pm) {
      paymentBreakdown[pm] = gt;
    }

    let items = [];
    try {
      items = JSON.parse(t.itemsJson || '[]');
    } catch (e) {
      items = [];
    }

    const seenProductKeysInTrx = {};
    items.forEach(function(it) {
      if (!it) return;
      const key = it.productId || it.name || 'UNKNOWN';
      if (!productSalesMap[key]) {
        productSalesMap[key] = {
          productId: it.productId || '',
          sku: it.sku || '',
          name: it.name || '',
          totalQty: 0,
          totalRevenue: 0,
          transactionCount: 0
        };
      }
      productSalesMap[key].totalQty += Number(it.qty) || 0;
      productSalesMap[key].totalRevenue += Number(it.subtotal) || 0;
      if (!seenProductKeysInTrx[key]) {
        seenProductKeysInTrx[key] = true;
        productSalesMap[key].transactionCount += 1;
      }
    });
  });

  let totalExpenses = 0;
  expMeta.rows.forEach(function(ex) {
    if (ex.isDeleted === 'TRUE') return;
    if (dateFromComp || dateToComp) {
      const expComp = parseDateComparable_(ex.expenseDate) || parseDateComparable_(ex.createdAt);
      if (dateFromComp && expComp && expComp < dateFromComp) return;
      if (dateToComp && expComp && expComp > dateToComp) return;
    }
    totalExpenses += Number(ex.amount) || 0;
  });

  let grossProfit = totalRevenue - totalCost;
  let netProfit = grossProfit - totalExpenses;
  const avgBasketSize = transactionCount > 0 ? Math.round(totalRevenue / transactionCount) : 0;

  // Hide cost and profit margins from non-admin roles
  if (authUser.role !== 'admin') {
    totalCost = 0;
    grossProfit = 0;
    netProfit = 0;
  }

  const topProducts = Object.keys(productSalesMap)
    .map(function(k) { return productSalesMap[k]; })
    .sort(function(a, b) {
      return b.totalQty - a.totalQty || b.totalRevenue - a.totalRevenue;
    })
    .slice(0, 10);

  const lowStockProducts = prodMeta.rows
    .filter(function(p) {
      return p.isDeleted !== 'TRUE' &&
        p.isActive === 'TRUE' &&
        (Number(p.stock) || 0) <= (Number(p.minStock) || 0);
    })
    .sort(function(a, b) {
      return (Number(a.stock) || 0) - (Number(b.stock) || 0);
    })
    .map(function(p) {
      return {
        id: p.id,
        sku: p.sku,
        name: p.name,
        category: p.category,
        stock: Number(p.stock) || 0,
        minStock: Number(p.minStock) || 0,
        unit: p.unit
      };
    });

  return respond_(true, 'Ringkasan dashboard berhasil dimuat', {
    totalRevenue: totalRevenue,
    totalCost: totalCost,
    grossProfit: grossProfit,
    totalExpenses: totalExpenses,
    netProfit: netProfit,
    transactionCount: transactionCount,
    avgBasketSize: avgBasketSize,
    paymentBreakdown: paymentBreakdown,
    topProducts: topProducts,
    lowStockProducts: lowStockProducts
  });
}

// 29. getUpdates (Delta Sync for Offline Mode)
function handleGetUpdates_(payload, authUser) {
  const since = typeof payload.since === 'string' ? payload.since.trim() : '';

  const filterDelta = function(rows) {
    return rows
      .filter(function(r) {
        if (!since) return true;
        return String(r.updatedAt || '') > since;
      })
      .map(stripInternalKeys_);
  };

  const products = filterDelta(readSheetRows_('products').rows);
  const customers = filterDelta(readSheetRows_('customers').rows);
  const allTransactions = readSheetRows_('transactions').rows;
  const transactions = filterDelta(allTransactions);
  const shiftsRaw = readSheetRows_('shifts').rows.filter(function(s) {
    return authUser.role === 'admin' || s.cashierUsername === authUser.username;
  });
  const shifts = filterDelta(shiftsRaw).map(function(s) {
    return enrichShiftWithSales_(s, allTransactions);
  });
  const expenses = filterDelta(readSheetRows_('expenses').rows);
  const storeSettings = filterDelta(readSheetRows_('store_settings').rows);

  return respond_(true, 'Data sinkronisasi delta berhasil dimuat', {
    products: products,
    customers: customers,
    transactions: transactions,
    shifts: shifts,
    expenses: expenses,
    storeSettings: storeSettings,
    serverTime: nowTimestamp_()
  });
}
