-- =====================================================================
-- デモ用のサンプルデータ（demo プロファイルのときだけ読み込まれる）
--   ・置き場所は db/demo。application-demo.properties で Flyway の読み込み先に足している
--   ・番号を V100 にしているのは、今後テーブルの変更（V3, V4 …）を足しても、必ずその後に入るようにするため
--   ・demo では起動のたびに DB を作り直すので、このファイルも毎回流れる
-- =====================================================================

-- ---------------------------------------------------------------------
-- 001：社員一覧（繰り返し・均等割り・変数・線のサンプル）
-- ---------------------------------------------------------------------
INSERT INTO report_layouts
	(report_id, line_no, item_type, value_type, outvalue, x, x2, y, y2, justify, font_name, font_size, format, linewidth, margin, repeat_count)
VALUES
	('001',  1, 'F',  NULL, NULL,       NULL,  NULL,   NULL,  NULL,  NULL, NULL,    NULL, NULL,   NULL, '5,5,5,5', NULL),
	('001',  2, 'H1', 'f',  '社員一覧',  85,    NULL,   12,    NULL,  NULL, 'MS明朝', 16,   'bold', NULL, NULL,      NULL),
	('001',  3, 'H2', 'f',  '名前',      12,    NULL,   20.5,  NULL,  4,    'MS明朝', 10.5, 'bold', NULL, NULL,      NULL),
	('001',  4, 'H2', 'f',  '住所',      52,    NULL,   20.5,  NULL,  4,    'MS明朝', 10.5, 'bold', NULL, NULL,      NULL),
	('001',  5, 'H2', 'f',  '性別',      172,   NULL,   20.5,  NULL,  4,    'MS明朝', 10.5, 'bold', NULL, NULL,      NULL),
	('001',  6, 'CS', NULL, NULL,       8,     200,    26,    33,    NULL, NULL,    NULL, NULL,   NULL, NULL,      '0,10,0,0'),
	('001',  7, 'B1', 'v',  'name',     12,    NULL,   27.5,  NULL,  6,    'MS明朝', 10.5, NULL,   NULL, NULL,      NULL),
	('001',  8, 'B1', 'v',  'add',      52,    NULL,   27.5,  NULL,  NULL, 'MS明朝', 10.5, NULL,   NULL, NULL,      NULL),
	('001',  9, 'B1', 'v',  'gen',      172,   NULL,   27.5,  NULL,  2,    'MS明朝', 10.5, NULL,   NULL, NULL,      NULL),
	('001', 10, 'CE', NULL, NULL,       NULL,  NULL,   NULL,  NULL,  NULL, NULL,    NULL, NULL,   NULL, NULL,      NULL),
	('001', 11, 'L',  NULL, NULL,       8,     200,    18,    18,    NULL, NULL,    NULL, NULL,   0.5,  NULL,      NULL),
	('001', 12, 'L',  NULL, NULL,       8,     200,    26,    26,    NULL, NULL,    NULL, NULL,   0.3,  NULL,      NULL),
	('001', 13, 'L',  NULL, NULL,       8,     200,    100,   100,   NULL, NULL,    NULL, NULL,   0.5,  NULL,      NULL),
	('001', 14, 'L',  NULL, NULL,       8,     8,      18,    100,   NULL, NULL,    NULL, NULL,   0.5,  NULL,      NULL),
	('001', 15, 'L',  NULL, NULL,       48,    48,     18,    100,   NULL, NULL,    NULL, NULL,   0.3,  NULL,      NULL),
	('001', 16, 'L',  NULL, NULL,       168,   168,    18,    100,   NULL, NULL,    NULL, NULL,   0.3,  NULL,      NULL),
	('001', 17, 'L',  NULL, NULL,       200,   200,    18,    100,   NULL, NULL,    NULL, NULL,   0.5,  NULL,      NULL);

-- ---------------------------------------------------------------------
-- 002：請求書（変数・QR コード・JAN バーコードのサンプル）
-- ---------------------------------------------------------------------
INSERT INTO report_layouts
	(report_id, line_no, item_type, value_type, outvalue, x, x2, y, y2, justify, font_name, font_size, format, linewidth, margin, repeat_count)
VALUES
	('002',  1, 'F',  NULL, NULL,                              NULL, NULL, NULL, NULL, NULL, NULL,    NULL, NULL,     NULL, '15,15,15,15', NULL),
	('002',  2, 'H1', 'f',  '請求書',                           75,   NULL, 5,    NULL, 5,    'MS明朝', 20,   'bold',   NULL, NULL,          NULL),
	('002',  3, 'L',  NULL, NULL,                              65,   115,  15,   15,   NULL, NULL,    NULL, NULL,     0.8,  NULL,          NULL),
	('002',  4, 'B1', 'v',  'customer',                        0,    NULL, 28,   NULL, NULL, 'MS明朝', 12,   NULL,     NULL, NULL,          NULL),
	('002',  5, 'H3', 'f',  '様',                               60,   NULL, 28,   NULL, NULL, 'MS明朝', 12,   NULL,     NULL, NULL,          NULL),
	('002',  6, 'L',  NULL, NULL,                              0,    70,   35,   35,   NULL, NULL,    NULL, NULL,     0.3,  NULL,          NULL),
	('002',  7, 'H3', 'f',  '下記のとおりご請求申し上げます。', 0,    NULL, 42,   NULL, NULL, 'MS明朝', 10.5, NULL,     NULL, NULL,          NULL),
	('002',  8, 'H2', 'f',  'ご請求金額',                       0,    NULL, 55,   NULL, 6,    'MS明朝', 12,   'bold',   NULL, NULL,          NULL),
	('002',  9, 'B1', 'v',  'amount',                          40,   NULL, 55,   NULL, NULL, 'MS明朝', 12,   'bold',   NULL, NULL,          NULL),
	('002', 10, 'L',  NULL, NULL,                              0,    100,  62,   62,   NULL, NULL,    NULL, NULL,     0.5,  NULL,          NULL),
	('002', 11, 'QR', 'f',  'https://example.com/invoice',     150,  175,  25,   50,   NULL, NULL,    NULL, NULL,     NULL, NULL,          NULL),
	('002', 12, 'BC', 'f',  '490123456789',                    0,    50,   240,  255,  NULL, NULL,    NULL, 'ean13',  NULL, NULL,          NULL);
