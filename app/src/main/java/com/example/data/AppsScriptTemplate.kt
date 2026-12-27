package com.example.data

object AppsScriptTemplate {
    const val CODE_GS = """/**
 * Do-IT abie — Google Apps Script Backend (Google Sheets Sync)
 * 1. Buat Google Spreadsheet baru -> Ekstensi -> Apps Script
 * 2. Tempel seluruh kode ini -> Deploy -> New deployment -> Web app
 * 3. Execute as: Me | Who has access: Anyone
 * 4. Salin Web App URL ke aplikasi Do-IT abie -> Lainnya -> Integrasi Google Sheets
 */

const API_TOKEN = ""; // Opsional: samakan dengan token di aplikasi

const SHEETS = {
  TRANSACTIONS: "Transaksi",
  CATEGORIES: "Kategori",
  POCKETS: "Kantong",
  MEMBERS: "Anggota",
  MONTHLY_REPORT: "Laporan_Bulanan"
};

function ensureSheets_() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const configs = [
    { name: SHEETS.TRANSACTIONS, headers: ["ID","Tanggal","Bulan","Tipe","Nominal","Kategori_ID","Nama_Kategori","Kantong_ID","Nama_Kantong","Anggota","Catatan","Updated_At"] },
    { name: SHEETS.CATEGORIES, headers: ["ID","Nama","Tipe","Icon","Warna","Budget_Bulanan"] },
    { name: SHEETS.POCKETS, headers: ["ID","Nama","Nomor_Label","Saldo_Awal","Target","Warna","Icon"] },
    { name: SHEETS.MEMBERS, headers: ["ID","Nama","Peran"] },
    { name: SHEETS.MONTHLY_REPORT, headers: ["Bulan","Total_Pemasukan","Total_Pengeluaran","Arus_Kas_Bersih","Rasio_Tabungan_%","Jumlah_Transaksi","Kategori_Terbesar","Nominal_Kategori_Terbesar","Diperbarui"] }
  ];
  configs.forEach(function(cfg) {
    let sh = ss.getSheetByName(cfg.name);
    if (!sh) {
      sh = ss.insertSheet(cfg.name);
      sh.getRange(1,1,1,cfg.headers.length).setValues([cfg.headers])
        .setFontWeight("bold").setBackground("#0F2942").setFontColor("#FFFFFF");
      sh.setFrozenRows(1);
    }
  });
  return ss;
}

function verifyToken_(token) {
  if (!API_TOKEN || API_TOKEN.trim() === "") return true;
  return token === API_TOKEN;
}

function jsonOut_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}

function doGet(e) {
  try {
    const p = e && e.parameter ? e.parameter : {};
    if (!verifyToken_(p.token || "")) return jsonOut_({ ok:false, error:"Token tidak valid" });
    const ss = ensureSheets_();
    const action = p.action || "ping";
    if (action === "ping") return jsonOut_({ ok:true, app:"Do-IT abie", spreadsheetName:ss.getName(), serverTime:new Date().toISOString() });
    if (action === "pullAll") return jsonOut_(readAllData_(ss));
    if (action === "monthlyReport") return jsonOut_({ ok:true, reports:rebuildMonthlyReports_(ss) });
    return jsonOut_({ ok:false, error:"Action tidak dikenal: " + action });
  } catch (err) { return jsonOut_({ ok:false, error:String(err) }); }
}

function doPost(e) {
  try {
    const body = JSON.parse(e && e.postData && e.postData.contents ? e.postData.contents : "{}");
    if (!verifyToken_(body.token || "")) return jsonOut_({ ok:false, error:"Token tidak valid" });
    const ss = ensureSheets_();
    const action = body.action || "ping";
    if (action === "ping") return jsonOut_({ ok:true, app:"Do-IT abie", spreadsheetName:ss.getName(), serverTime:new Date().toISOString() });
    if (action === "pullAll") return jsonOut_(readAllData_(ss));
    if (action === "syncAll") {
      if (Array.isArray(body.categories)) writeSheetRows_(ss.getSheetByName(SHEETS.CATEGORIES), body.categories.map(c => [c.id,c.name,c.type,c.iconKey,c.colorKey,c.monthlyBudget||0]), 6);
      if (Array.isArray(body.pockets)) writeSheetRows_(ss.getSheetByName(SHEETS.POCKETS), body.pockets.map(p => [p.id,p.name,p.accountLabel||"",p.initialBalance||0,p.goalAmount||0,p.colorKey,p.iconKey]), 7);
      if (Array.isArray(body.members)) writeSheetRows_(ss.getSheetByName(SHEETS.MEMBERS), body.members.map(m => [m.id,m.name,m.role||""]), 3);
      if (Array.isArray(body.transactions)) writeSheetRows_(ss.getSheetByName(SHEETS.TRANSACTIONS), body.transactions.map(t => txToRow_(t)), 12);
      const reports = rebuildMonthlyReports_(ss);
      return jsonOut_({ ok:true, spreadsheetName:ss.getName(), syncedAt:new Date().toISOString(), reports:reports });
    }
    if (action === "addTransaction" || action === "updateTransaction") {
      upsertRowById_(ss.getSheetByName(SHEETS.TRANSACTIONS), txToRow_(body.transaction));
      return jsonOut_({ ok:true, id:body.transaction.id, reports:rebuildMonthlyReports_(ss) });
    }
    if (action === "deleteTransaction") {
      deleteRowById_(ss.getSheetByName(SHEETS.TRANSACTIONS), body.id);
      return jsonOut_({ ok:true, deletedId:body.id, reports:rebuildMonthlyReports_(ss) });
    }
    if (action === "generateMonthlyReport") return jsonOut_({ ok:true, reports:rebuildMonthlyReports_(ss) });
    return jsonOut_({ ok:false, error:"Action tidak dikenal: " + action });
  } catch (err) { return jsonOut_({ ok:false, error:String(err) }); }
}

function txToRow_(t) {
  return [t.id||"", t.dateIso||"", (t.dateIso||"").substring(0,7), t.type||"EXPENSE", Number(t.amount||0), t.categoryId||"", t.categoryName||"", t.pocketId||"", t.pocketName||"", t.memberName||"", t.note||"", t.updatedAt||Date.now()];
}

function writeSheetRows_(sh, rows, cols) {
  const last = sh.getLastRow();
  if (last > 1) sh.getRange(2,1,last-1,cols).clearContent();
  if (rows.length > 0) sh.getRange(2,1,rows.length,cols).setValues(rows);
}

function upsertRowById_(sh, row) {
  const last = sh.getLastRow();
  if (last > 1) {
    const ids = sh.getRange(2,1,last-1,1).getValues();
    for (let i=0; i<ids.length; i++) {
      if (String(ids[i][0]) === String(row[0])) { sh.getRange(i+2,1,1,row.length).setValues([row]); return; }
    }
  }
  sh.appendRow(row);
}

function deleteRowById_(sh, id) {
  const last = sh.getLastRow();
  if (last <= 1) return;
  const ids = sh.getRange(2,1,last-1,1).getValues();
  for (let i=ids.length-1; i>=0; i--) {
    if (String(ids[i][0]) === String(id)) { sh.deleteRow(i+2); return; }
  }
}

function readAllData_(ss) {
  const read = name => { const v = ss.getSheetByName(name).getDataRange().getValues(); return v.length > 1 ? v.slice(1).filter(r => r[0]) : []; };
  return {
    ok: true,
    spreadsheetName: ss.getName(),
    transactions: read(SHEETS.TRANSACTIONS).map(r => ({ id:String(r[0]), dateIso:String(r[1]), type:String(r[3]||"EXPENSE"), amount:Number(r[4]||0), categoryId:String(r[5]||""), categoryName:String(r[6]||""), pocketId:String(r[7]||""), pocketName:String(r[8]||""), memberName:String(r[9]||""), note:String(r[10]||""), updatedAt:Number(r[11]||Date.now()) })),
    categories: read(SHEETS.CATEGORIES).map(r => ({ id:String(r[0]), name:String(r[1]), type:String(r[2]||"EXPENSE"), iconKey:String(r[3]||"TAG"), colorKey:String(r[4]||"AMBER"), monthlyBudget:Number(r[5]||0) })),
    pockets: read(SHEETS.POCKETS).map(r => ({ id:String(r[0]), name:String(r[1]), accountLabel:String(r[2]||""), initialBalance:Number(r[3]||0), goalAmount:Number(r[4]||0), colorKey:String(r[5]||"CYAN"), iconKey:String(r[6]||"WALLET") })),
    members: read(SHEETS.MEMBERS).map(r => ({ id:String(r[0]), name:String(r[1]), role:String(r[2]||"") }))
  };
}

function rebuildMonthlyReports_(ss) {
  const values = ss.getSheetByName(SHEETS.TRANSACTIONS).getDataRange().getValues().slice(1);
  const byMonth = {};
  values.forEach(r => {
    if (!r[0]) return;
    const m = String(r[2] || String(r[1]).substring(0,7));
    if (!byMonth[m]) byMonth[m] = { income:0, expense:0, count:0, cats:{} };
    const amt = Number(r[4]||0), type = String(r[3]||"EXPENSE").toUpperCase(), cat = String(r[6]||"Lainnya");
    byMonth[m].count++;
    if (type === "INCOME") byMonth[m].income += amt;
    else { byMonth[m].expense += amt; byMonth[m].cats[cat] = (byMonth[m].cats[cat]||0) + amt; }
  });
  const nowStr = Utilities.formatDate(new Date(), Session.getScriptTimeZone(), "yyyy-MM-dd HH:mm");
  const rows = Object.keys(byMonth).sort().reverse().map(m => {
    const d = byMonth[m], net = d.income - d.expense;
    const rate = d.income > 0 ? Math.round((net/d.income)*1000)/10 : 0;
    let topCat = "-", topAmt = 0;
    Object.keys(d.cats).forEach(k => { if (d.cats[k] > topAmt) { topAmt = d.cats[k]; topCat = k; } });
    return [m, d.income, d.expense, net, rate, d.count, topCat, topAmt, nowStr];
  });
  const sh = ss.getSheetByName(SHEETS.MONTHLY_REPORT);
  writeSheetRows_(sh, rows, 9);
  if (rows.length > 0) {
    sh.getRange(2,2,rows.length,3).setNumberFormat("#,##0");
    sh.getRange(2,8,rows.length,1).setNumberFormat("#,##0");
  }
  return rows.map(r => ({ month:r[0], income:r[1], expense:r[2], net:r[3], savingRate:r[4], count:r[5], topCategory:r[6], topCategoryAmount:r[7] }));
}"""
}
