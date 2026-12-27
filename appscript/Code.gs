/**
 * ============================================================
 * Do-IT abie — Google Apps Script Backend (Google Sheets Sync)
 * ============================================================
 * Cara Deploy:
 * 1. Buat Google Spreadsheet baru di Google Drive (mis. "Do-IT abie Keuangan Keluarga").
 * 2. Klik menu Extensions (Ekstensi) -> Apps Script.
 * 3. Hapus semua kode bawaan lalu tempel seluruh kode ini.
 * 4. (Opsional) Isi API_TOKEN di bawah jika ingin menambah kunci keamanan.
 * 5. Klik Deploy -> New deployment -> pilih jenis "Web app".
 *    - Execute as: Me
 *    - Who has access: Anyone
 * 6. Salin Web App URL (https://script.google.com/macros/s/.../exec)
 *    lalu tempel di aplikasi Do-IT abie -> Lainnya -> Integrasi Google Sheets.
 */

const API_TOKEN = ""; // Kosongkan jika tanpa token, atau samakan dengan aplikasi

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
    {
      name: SHEETS.TRANSACTIONS,
      headers: [
        "ID", "Tanggal", "Bulan", "Tipe", "Nominal", "Kategori_ID",
        "Nama_Kategori", "Kantong_ID", "Nama_Kantong", "Anggota",
        "Catatan", "Updated_At"
      ]
    },
    {
      name: SHEETS.CATEGORIES,
      headers: ["ID", "Nama", "Tipe", "Icon", "Warna", "Budget_Bulanan"]
    },
    {
      name: SHEETS.POCKETS,
      headers: ["ID", "Nama", "Nomor_Label", "Saldo_Awal", "Target", "Warna", "Icon"]
    },
    {
      name: SHEETS.MEMBERS,
      headers: ["ID", "Nama", "Peran"]
    },
    {
      name: SHEETS.MONTHLY_REPORT,
      headers: [
        "Bulan", "Total_Pemasukan", "Total_Pengeluaran", "Arus_Kas_Bersih",
        "Rasio_Tabungan_%", "Jumlah_Transaksi", "Kategori_Terbesar",
        "Nominal_Kategori_Terbesar", "Diperbarui"
      ]
    }
  ];

  configs.forEach(function (cfg) {
    let sh = ss.getSheetByName(cfg.name);
    if (!sh) {
      sh = ss.insertSheet(cfg.name);
      sh.getRange(1, 1, 1, cfg.headers.length).setValues([cfg.headers]);
      sh.getRange(1, 1, 1, cfg.headers.length)
        .setFontWeight("bold")
        .setBackground("#0F2942")
        .setFontColor("#FFFFFF");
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
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function doGet(e) {
  try {
    const params = e && e.parameter ? e.parameter : {};
    if (!verifyToken_(params.token || "")) {
      return jsonOut_({ ok: false, error: "Token tidak valid" });
    }
    const action = params.action || "ping";
    const ss = ensureSheets_();

    if (action === "ping") {
      return jsonOut_({
        ok: true,
        app: "Do-IT abie",
        spreadsheetName: ss.getName(),
        serverTime: new Date().toISOString()
      });
    }

    if (action === "pullAll") {
      return jsonOut_(readAllData_(ss));
    }

    if (action === "monthlyReport") {
      const month = params.month || Utilities.formatDate(new Date(), Session.getScriptTimeZone(), "yyyy-MM");
      const summary = rebuildMonthlyReports_(ss);
      return jsonOut_({ ok: true, month: month, reports: summary });
    }

    return jsonOut_({ ok: false, error: "Action GET tidak dikenal: " + action });
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err) });
  }
}

function doPost(e) {
  try {
    const raw = e && e.postData && e.postData.contents ? e.postData.contents : "{}";
    const body = JSON.parse(raw);
    if (!verifyToken_(body.token || "")) {
      return jsonOut_({ ok: false, error: "Token tidak valid" });
    }

    const action = body.action || "ping";
    const ss = ensureSheets_();

    if (action === "ping") {
      return jsonOut_({
        ok: true,
        app: "Do-IT abie",
        spreadsheetName: ss.getName(),
        serverTime: new Date().toISOString()
      });
    }

    if (action === "pullAll") {
      return jsonOut_(readAllData_(ss));
    }

    if (action === "syncAll") {
      if (Array.isArray(body.categories)) {
        writeSheetRows_(ss.getSheetByName(SHEETS.CATEGORIES), body.categories.map(function (c) {
          return [c.id, c.name, c.type, c.iconKey, c.colorKey, c.monthlyBudget || 0];
        }), 6);
      }
      if (Array.isArray(body.pockets)) {
        writeSheetRows_(ss.getSheetByName(SHEETS.POCKETS), body.pockets.map(function (p) {
          return [p.id, p.name, p.accountLabel || "", p.initialBalance || 0, p.goalAmount || 0, p.colorKey, p.iconKey];
        }), 7);
      }
      if (Array.isArray(body.members)) {
        writeSheetRows_(ss.getSheetByName(SHEETS.MEMBERS), body.members.map(function (m) {
          return [m.id, m.name, m.role || ""];
        }), 3);
      }
      if (Array.isArray(body.transactions)) {
        writeSheetRows_(ss.getSheetByName(SHEETS.TRANSACTIONS), body.transactions.map(function (t) {
          return txToRow_(t);
        }), 12);
      }
      const reports = rebuildMonthlyReports_(ss);
      return jsonOut_({
        ok: true,
        syncedAt: new Date().toISOString(),
        counts: {
          transactions: (body.transactions || []).length,
          categories: (body.categories || []).length,
          pockets: (body.pockets || []).length,
          members: (body.members || []).length
        },
        reports: reports
      });
    }

    if (action === "addTransaction" || action === "updateTransaction") {
      upsertRowById_(ss.getSheetByName(SHEETS.TRANSACTIONS), txToRow_(body.transaction));
      const reports = rebuildMonthlyReports_(ss);
      return jsonOut_({ ok: true, id: body.transaction.id, reports: reports });
    }

    if (action === "deleteTransaction") {
      deleteRowById_(ss.getSheetByName(SHEETS.TRANSACTIONS), body.id);
      const reports = rebuildMonthlyReports_(ss);
      return jsonOut_({ ok: true, deletedId: body.id, reports: reports });
    }

    if (action === "generateMonthlyReport") {
      const reports = rebuildMonthlyReports_(ss);
      return jsonOut_({ ok: true, reports: reports, updatedAt: new Date().toISOString() });
    }

    return jsonOut_({ ok: false, error: "Action POST tidak dikenal: " + action });
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err) });
  }
}

function txToRow_(t) {
  return [
    t.id || "",
    t.dateIso || "",
    (t.dateIso || "").substring(0, 7),
    t.type || "EXPENSE",
    Number(t.amount || 0),
    t.categoryId || "",
    t.categoryName || "",
    t.pocketId || "",
    t.pocketName || "",
    t.memberName || "",
    t.note || "",
    t.updatedAt || Date.now()
  ];
}

function writeSheetRows_(sheet, rows, numCols) {
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    sheet.getRange(2, 1, lastRow - 1, numCols).clearContent();
  }
  if (rows.length > 0) {
    sheet.getRange(2, 1, rows.length, numCols).setValues(rows);
  }
}

function upsertRowById_(sheet, row) {
  const id = String(row[0]);
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    const ids = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let i = 0; i < ids.length; i++) {
      if (String(ids[i][0]) === id) {
        sheet.getRange(i + 2, 1, 1, row.length).setValues([row]);
        return;
      }
    }
  }
  sheet.appendRow(row);
}

function deleteRowById_(sheet, id) {
  const target = String(id);
  const lastRow = sheet.getLastRow();
  if (lastRow <= 1) return;
  const ids = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
  for (let i = ids.length - 1; i >= 0; i--) {
    if (String(ids[i][0]) === target) {
      sheet.deleteRow(i + 2);
      return;
    }
  }
}

function readSheetObjects_(sheet) {
  const values = sheet.getDataRange().getValues();
  if (values.length <= 1) return [];
  return values.slice(1);
}

function readAllData_(ss) {
  const txRows = readSheetObjects_(ss.getSheetByName(SHEETS.TRANSACTIONS));
  const catRows = readSheetObjects_(ss.getSheetByName(SHEETS.CATEGORIES));
  const pocketRows = readSheetObjects_(ss.getSheetByName(SHEETS.POCKETS));
  const memberRows = readSheetObjects_(ss.getSheetByName(SHEETS.MEMBERS));

  return {
    ok: true,
    spreadsheetName: ss.getName(),
    serverTime: new Date().toISOString(),
    transactions: txRows.filter(function (r) { return r[0]; }).map(function (r) {
      return {
        id: String(r[0]),
        dateIso: String(r[1]),
        type: String(r[3] || "EXPENSE"),
        amount: Number(r[4] || 0),
        categoryId: String(r[5] || ""),
        categoryName: String(r[6] || ""),
        pocketId: String(r[7] || ""),
        pocketName: String(r[8] || ""),
        memberName: String(r[9] || ""),
        note: String(r[10] || ""),
        updatedAt: Number(r[11] || Date.now())
      };
    }),
    categories: catRows.filter(function (r) { return r[0]; }).map(function (r) {
      return {
        id: String(r[0]),
        name: String(r[1]),
        type: String(r[2] || "EXPENSE"),
        iconKey: String(r[3] || "SHOPPING"),
        colorKey: String(r[4] || "BLUE"),
        monthlyBudget: Number(r[5] || 0)
      };
    }),
    pockets: pocketRows.filter(function (r) { return r[0]; }).map(function (r) {
      return {
        id: String(r[0]),
        name: String(r[1]),
        accountLabel: String(r[2] || ""),
        initialBalance: Number(r[3] || 0),
        goalAmount: Number(r[4] || 0),
        colorKey: String(r[5] || "CYAN"),
        iconKey: String(r[6] || "WALLET")
      };
    }),
    members: memberRows.filter(function (r) { return r[0]; }).map(function (r) {
      return {
        id: String(r[0]),
        name: String(r[1]),
        role: String(r[2] || "")
      };
    })
  };
}

function rebuildMonthlyReports_(ss) {
  const txRows = readSheetObjects_(ss.getSheetByName(SHEETS.TRANSACTIONS));
  const byMonth = {};

  txRows.forEach(function (r) {
    if (!r[0]) return;
    const month = String(r[2] || String(r[1]).substring(0, 7));
    if (!month || month.length < 7) return;
    if (!byMonth[month]) {
      byMonth[month] = { income: 0, expense: 0, count: 0, catExpense: {} };
    }
    const amt = Number(r[4] || 0);
    const type = String(r[3] || "EXPENSE").toUpperCase();
    const catName = String(r[6] || "Lainnya");
    byMonth[month].count += 1;
    if (type === "INCOME") {
      byMonth[month].income += amt;
    } else {
      byMonth[month].expense += amt;
      byMonth[month].catExpense[catName] = (byMonth[month].catExpense[catName] || 0) + amt;
    }
  });

  const months = Object.keys(byMonth).sort().reverse();
  const nowStr = Utilities.formatDate(new Date(), Session.getScriptTimeZone(), "yyyy-MM-dd HH:mm");
  const reportRows = months.map(function (m) {
    const d = byMonth[m];
    const net = d.income - d.expense;
    const savingRate = d.income > 0 ? Math.round((net / d.income) * 1000) / 10 : 0;
    let topCat = "-";
    let topAmt = 0;
    Object.keys(d.catExpense).forEach(function (k) {
      if (d.catExpense[k] > topAmt) {
        topAmt = d.catExpense[k];
        topCat = k;
      }
    });
    return [m, d.income, d.expense, net, savingRate, d.count, topCat, topAmt, nowStr];
  });

  const sh = ss.getSheetByName(SHEETS.MONTHLY_REPORT);
  writeSheetRows_(sh, reportRows, 9);
  if (reportRows.length > 0) {
    sh.getRange(2, 2, reportRows.length, 3).setNumberFormat("#,##0");
    sh.getRange(2, 8, reportRows.length, 1).setNumberFormat("#,##0");
  }
  return reportRows.map(function (r) {
    return {
      month: r[0], income: r[1], expense: r[2], net: r[3],
      savingRate: r[4], count: r[5], topCategory: r[6], topCategoryAmount: r[7]
    };
  });
}
