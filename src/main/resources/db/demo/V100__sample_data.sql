-- =====================================================================
-- デモ用のサンプルデータ（demo プロファイルのときだけ読み込まれる）
--   ・置き場所は db/demo。application-demo.properties で Flyway の読み込み先に足している
--   ・番号を V100 にしているのは、今後テーブルの変更（V3, V4 …）を足しても、必ずその後に入るようにするため
--   ・demo では起動のたびに DB を作り直すので、このファイルも毎回流れる
--
--   実務の帳票を参考にしつつ、レイアウトはこのデモ用に作ったオリジナル。
--   会社名・住所・電話番号・登録番号・口座・URL はすべて架空（URL は例示用ドメイン example.com）。
--   座標は mm で、余白（F の margin）の左上からの距離。値の種類 v（変数）は {名前} と表示される。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 001：請求書（明細の繰り返し・変数・均等割り・QR コード・CODE128）
--   余白 10mm → 描ける範囲は 幅 190mm × 高さ 277mm
-- ---------------------------------------------------------------------
INSERT INTO report_layouts
	(report_id, line_no, item_type, value_type, outvalue, x, x2, y, y2, justify, font_name, font_size, format, linewidth, margin, repeat_count)
VALUES
	-- 用紙
	('001',  1, 'F',  NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '10,10,10,10', NULL),
	-- 表題
	('001',  2, 'H1', 'f',  '請求書',            75,   NULL, 5,    NULL, 5,    'MS明朝', 22,   'bold', NULL, NULL, NULL),
	('001',  3, 'L',  NULL, NULL,                70,   120,  16,   16,   NULL, NULL,    NULL, NULL,   0.8,  NULL, NULL),
	-- 請求番号・発行日（右上）
	('001',  4, 'H3', 'f',  '請求番号',          128,  NULL, 22,   NULL, 4,    'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('001',  5, 'B1', 'v',  'invoiceNo',         150,  NULL, 22,   NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('001',  6, 'H3', 'f',  '発行日',            128,  NULL, 27,   NULL, 4,    'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('001',  7, 'B1', 'v',  'issueDate',         150,  NULL, 27,   NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	-- 宛名
	('001',  8, 'B1', 'v',  'customerName',      0,    NULL, 28,   NULL, NULL, 'MS明朝', 14,   NULL,   NULL, NULL, NULL),
	('001',  9, 'H3', 'f',  '御中',              82,   NULL, 29,   NULL, NULL, 'MS明朝', 12,   NULL,   NULL, NULL, NULL),
	('001', 10, 'L',  NULL, NULL,                0,    95,   36,   36,   NULL, NULL,    NULL, NULL,   0.4,  NULL, NULL),
	('001', 11, 'H3', 'f',  '下記のとおりご請求申し上げます。', 0, NULL, 42, NULL, NULL, 'MS明朝', 10, NULL, NULL, NULL, NULL),
	-- 発行元（架空）
	('001', 12, 'H3', 'f',  '株式会社デモ商事',  128,  NULL, 36,   NULL, NULL, 'MS明朝', 11,   'bold', NULL, NULL, NULL),
	('001', 13, 'H3', 'f',  '〒100-0000 東京都千代田区架空町1-2-3', 128, NULL, 42, NULL, NULL, 'MS明朝', 8, NULL, NULL, NULL, NULL),
	('001', 14, 'H3', 'f',  'TEL 03-0000-0000',  128,  NULL, 46.5, NULL, NULL, 'MS明朝', 8,    NULL,   NULL, NULL, NULL),
	('001', 15, 'H3', 'f',  '登録番号 T0000000000000', 128, NULL, 51, NULL, NULL, 'MS明朝', 8,    NULL,   NULL, NULL, NULL),
	-- ご請求金額
	('001', 16, 'H2', 'f',  'ご請求金額（税込）', 0,   NULL, 52,   NULL, NULL, 'MS明朝', 12,   'bold', NULL, NULL, NULL),
	('001', 17, 'B1', 'v',  'totalAmount',       52,   NULL, 52,   NULL, NULL, 'MS明朝', 14,   'bold', NULL, NULL, NULL),
	('001', 18, 'L',  NULL, NULL,                0,    100,  60,   60,   NULL, NULL,    NULL, NULL,   0.6,  NULL, NULL),
	-- 明細の見出し
	('001', 19, 'L',  NULL, NULL,                0,    190,  68,   68,   NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('001', 20, 'H2', 'f',  '品名',              3,    NULL, 70,   NULL, 8,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('001', 21, 'H2', 'f',  '数量',              111,  NULL, 70,   NULL, 3,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('001', 22, 'H2', 'f',  '単価',              131,  NULL, 70,   NULL, 4,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('001', 23, 'H2', 'f',  '金額',              160,  NULL, 70,   NULL, 4,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('001', 24, 'L',  NULL, NULL,                0,    190,  76,   76,   NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	-- 明細（1行 8mm × 12行）
	('001', 25, 'CS', NULL, NULL,                0,    190,  76,   84,   NULL, NULL,    NULL, NULL,   NULL, NULL, '0,12,0,0'),
	('001', 26, 'B1', 'v',  'itemName',          3,    NULL, 78,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 27, 'B1', 'v',  'qty',               111,  NULL, 78,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 28, 'B1', 'v',  'unitPrice',         131,  NULL, 78,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 29, 'B1', 'v',  'amount',            160,  NULL, 78,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 30, 'L',  NULL, NULL,                0,    190,  84,   84,   NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('001', 31, 'CE', NULL, NULL,                NULL, NULL, NULL, NULL, NULL, NULL,    NULL, NULL,   NULL, NULL, NULL),
	-- 明細の縦線・下線（76 + 8 × 12 = 172）
	('001', 32, 'L',  NULL, NULL,                0,    0,    68,   172,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('001', 33, 'L',  NULL, NULL,                108,  108,  68,   172,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 34, 'L',  NULL, NULL,                128,  128,  68,   172,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 35, 'L',  NULL, NULL,                155,  155,  68,   172,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 36, 'L',  NULL, NULL,                190,  190,  68,   172,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('001', 37, 'L',  NULL, NULL,                0,    190,  172,  172,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	-- 小計・消費税・合計
	('001', 38, 'H3', 'f',  '小計',              131,  NULL, 174,  NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 39, 'B1', 'v',  'subtotal',          158,  NULL, 174,  NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 40, 'L',  NULL, NULL,                128,  190,  180,  180,  NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('001', 41, 'H3', 'f',  '消費税（10%）',     131,  NULL, 182,  NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('001', 42, 'B1', 'v',  'tax',               158,  NULL, 182,  NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('001', 43, 'L',  NULL, NULL,                128,  190,  188,  188,  NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('001', 44, 'H2', 'f',  '合計',              131,  NULL, 190,  NULL, NULL, 'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('001', 45, 'B1', 'v',  'total',             158,  NULL, 190,  NULL, NULL, 'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('001', 46, 'L',  NULL, NULL,                128,  190,  196,  196,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('001', 47, 'L',  NULL, NULL,                128,  128,  172,  196,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 48, 'L',  NULL, NULL,                155,  155,  172,  196,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 49, 'L',  NULL, NULL,                190,  190,  172,  196,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	-- 備考
	('001', 50, 'H3', 'f',  '備考',              2,    NULL, 206,  NULL, NULL, 'MS明朝', 9,    'bold', NULL, NULL, NULL),
	('001', 51, 'L',  NULL, NULL,                0,    120,  204,  204,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 52, 'L',  NULL, NULL,                0,    120,  232,  232,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 53, 'L',  NULL, NULL,                0,    0,    204,  232,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 54, 'L',  NULL, NULL,                120,  120,  204,  232,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('001', 55, 'B1', 'v',  'remarks',           3,    NULL, 212,  NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	-- お支払い（架空の口座）
	('001', 56, 'H3', 'f',  'お振込先：デモ銀行 本店営業部 普通 0000000', 0, NULL, 238, NULL, NULL, 'MS明朝', 9, NULL, NULL, NULL, NULL),
	('001', 57, 'H3', 'f',  'お支払期限',        0,    NULL, 244,  NULL, 5,    'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('001', 58, 'B1', 'v',  'dueDate',           20,   NULL, 244,  NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	-- 請求番号のバーコード（CODE128）と、支払い用の QR コード（サンプル値）
	('001', 59, 'BC', 'f',  'INV-2026-0001',     0,    60,   252,  264,  NULL, NULL,    NULL, 'code128', NULL, NULL, NULL),
	('001', 60, 'H3', 'f',  'INV-2026-0001',     18,   NULL, 265.5, NULL, NULL, 'MS明朝', 7,   NULL,   NULL, NULL, NULL),
	('001', 61, 'QR', 'f',  'https://example.com/pay/INV-2026-0001', 165, 190, 238, 263, NULL, NULL, NULL, NULL, NULL, NULL, NULL),
	('001', 62, 'H3', 'f',  'お支払いはこちら',  163,  NULL, 264,  NULL, NULL, 'MS明朝', 7,    NULL,   NULL, NULL, NULL),
	-- 注意書き
	('001', 63, 'H3', 'f',  '※この帳票はデモ用のサンプルです。会社名・番号・URLはすべて架空のものです。', 0, NULL, 271, NULL, NULL, 'MS明朝', 7, NULL, NULL, NULL, NULL);

-- ---------------------------------------------------------------------
-- 002：社員名簿（A4 横。列の多い一覧表の繰り返し・均等割りの見出し）
--   用紙設定（F）の format = 'landscape' で A4 横
--   余白 10mm → 描ける範囲は 幅 277mm × 高さ 190mm
-- ---------------------------------------------------------------------
INSERT INTO report_layouts
	(report_id, line_no, item_type, value_type, outvalue, x, x2, y, y2, justify, font_name, font_size, format, linewidth, margin, repeat_count)
VALUES
	('002',  1, 'F',  NULL, NULL,                NULL, NULL, NULL, NULL, NULL, NULL,    NULL, 'landscape', NULL, '10,10,10,10', NULL),
	-- 表題と条件
	('002',  2, 'H1', 'f',  '社員名簿',          119.5, NULL, 5,   NULL, 6,    'MS明朝', 18,   'bold', NULL, NULL, NULL),
	('002',  3, 'L',  NULL, NULL,                113,  164,  15,   15,   NULL, NULL,    NULL, NULL,   0.8,  NULL, NULL),
	('002',  4, 'H3', 'f',  '対象部署',          0,    NULL, 20,   NULL, 5,    'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('002',  5, 'B1', 'v',  'targetDept',        18,   NULL, 20,   NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('002',  6, 'H3', 'f',  '作成日',            225,  NULL, 20,   NULL, 4,    'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('002',  7, 'B1', 'v',  'createdDate',       240,  NULL, 20,   NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	-- 見出し（9列）
	('002',  8, 'L',  NULL, NULL,                0,    277,  26,   26,   NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('002',  9, 'H2', 'f',  'No',                3,    NULL, 28,   NULL, NULL, 'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 10, 'H2', 'f',  '社員番号',          14,   NULL, 28,   NULL, 5,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 11, 'H2', 'f',  '氏名',              40,   NULL, 28,   NULL, 6,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 12, 'H2', 'f',  'フリガナ',          77,   NULL, 28,   NULL, 6,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 13, 'H2', 'f',  '所属',              117,  NULL, 28,   NULL, 6,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 14, 'H2', 'f',  '役職',              162,  NULL, 28,   NULL, 4,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 15, 'H2', 'f',  '入社日',            187,  NULL, 28,   NULL, 5,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 16, 'H2', 'f',  '内線',              212,  NULL, 28,   NULL, 3,    'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 17, 'H2', 'f',  'メールアドレス',    230,  NULL, 28,   NULL, NULL, 'MS明朝', 10,   'bold', NULL, NULL, NULL),
	('002', 18, 'L',  NULL, NULL,                0,    277,  34,   34,   NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	-- 明細（1行 8mm × 18行）
	('002', 19, 'CS', NULL, NULL,                0,    277,  34,   42,   NULL, NULL,    NULL, NULL,   NULL, NULL, '0,18,0,0'),
	('002', 20, 'B1', 'v',  'no',                3,    NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 21, 'B1', 'v',  'empNo',             14,   NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 22, 'B1', 'v',  'employeeName',      40,   NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 23, 'B1', 'v',  'kana',              77,   NULL, 36.5, NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('002', 24, 'B1', 'v',  'department',        117,  NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 25, 'B1', 'v',  'position',          162,  NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 26, 'B1', 'v',  'joinDate',          187,  NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 27, 'B1', 'v',  'ext',               212,  NULL, 36,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('002', 28, 'B1', 'v',  'email',             230,  NULL, 36.5, NULL, NULL, 'MS明朝', 9,    NULL,   NULL, NULL, NULL),
	('002', 29, 'L',  NULL, NULL,                0,    277,  42,   42,   NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('002', 30, 'CE', NULL, NULL,                NULL, NULL, NULL, NULL, NULL, NULL,    NULL, NULL,   NULL, NULL, NULL),
	-- 縦線・下線（34 + 8 × 18 = 178）
	('002', 31, 'L',  NULL, NULL,                0,    0,    26,   178,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('002', 32, 'L',  NULL, NULL,                12,   12,   26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 33, 'L',  NULL, NULL,                38,   38,   26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 34, 'L',  NULL, NULL,                75,   75,   26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 35, 'L',  NULL, NULL,                115,  115,  26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 36, 'L',  NULL, NULL,                160,  160,  26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 37, 'L',  NULL, NULL,                185,  185,  26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 38, 'L',  NULL, NULL,                210,  210,  26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 39, 'L',  NULL, NULL,                228,  228,  26,   178,  NULL, NULL,    NULL, NULL,   0.3,  NULL, NULL),
	('002', 40, 'L',  NULL, NULL,                277,  277,  26,   178,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	('002', 41, 'L',  NULL, NULL,                0,    277,  178,  178,  NULL, NULL,    NULL, NULL,   0.5,  NULL, NULL),
	-- 注意書き
	('002', 42, 'H3', 'f',  '※この帳票はデモ用のサンプルです。', 0, NULL, 182, NULL, NULL, 'MS明朝', 7, NULL, NULL, NULL, NULL);

-- ---------------------------------------------------------------------
-- 003：宛名ラベル（A4 10面 = 2列 × 5段。1面 86.4mm × 50.8mm）
--   余白を「上下 21.5mm・左右 18.6mm」にすると、ラベルの面がちょうど 2列 × 5段で並ぶ
--   繰り返し '0,5,0,2' = 下に 5段・右に 2列（どちらも元の 1回を含む）
--   ※ 枠線は位置確認用（実際のラベル用紙では消してよい）
-- ---------------------------------------------------------------------
INSERT INTO report_layouts
	(report_id, line_no, item_type, value_type, outvalue, x, x2, y, y2, justify, font_name, font_size, format, linewidth, margin, repeat_count)
VALUES
	('003',  1, 'F',  NULL, NULL,                NULL, NULL, NULL, NULL, NULL, NULL,    NULL, NULL,   NULL, '21.5,21.5,18.6,18.6', NULL),
	('003',  2, 'CS', NULL, NULL,                0,    86.4, 0,    50.8, NULL, NULL,    NULL, NULL,   NULL, NULL, '0,5,0,2'),
	-- 1面分の枠（位置確認用）
	('003',  3, 'L',  NULL, NULL,                0,    86.4, 0,    0,    NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('003',  4, 'L',  NULL, NULL,                0,    86.4, 50.8, 50.8, NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('003',  5, 'L',  NULL, NULL,                0,    0,    0,    50.8, NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	('003',  6, 'L',  NULL, NULL,                86.4, 86.4, 0,    50.8, NULL, NULL,    NULL, NULL,   0.1,  NULL, NULL),
	-- 宛先
	('003',  7, 'H3', 'f',  '〒',                6,    NULL, 6,    NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('003',  8, 'B1', 'v',  'zipCode',           10,   NULL, 6,    NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('003',  9, 'B1', 'v',  'address1',          6,    NULL, 12,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('003', 10, 'B1', 'v',  'address2',          6,    NULL, 17.5, NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('003', 11, 'B1', 'v',  'companyName',       6,    NULL, 25,   NULL, NULL, 'MS明朝', 10,   NULL,   NULL, NULL, NULL),
	('003', 12, 'B1', 'v',  'personName',        12,   NULL, 33,   NULL, NULL, 'MS明朝', 14,   NULL,   NULL, NULL, NULL),
	('003', 13, 'H3', 'f',  '様',                66,   NULL, 33,   NULL, NULL, 'MS明朝', 14,   NULL,   NULL, NULL, NULL),
	('003', 14, 'CE', NULL, NULL,                NULL, NULL, NULL, NULL, NULL, NULL,    NULL, NULL,   NULL, NULL, NULL);
