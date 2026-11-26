CREATE TABLE report_layouts(
	report_id VARCHAR(3) NOT NULL,
	line_no INTEGER NOT NULL,
	item_type VARCHAR(5) NOT NULL CHECK (item_type IN ('F','H1','H2','H3','B1','B2','B3','L','CS','CE')),
	value_type CHAR(1) CHECK (value_type IN ('v','f')),
	outvalue VARCHAR(50),
	x NUMERIC(10,4),
	x2 NUMERIC(10,4),
	y NUMERIC(10,4),
	y2 NUMERIC(10,4),
	justify NUMERIC(10,4),
	font_name VARCHAR(50),
	font_size NUMERIC(4,1),
	format VARCHAR(30),
	linewidth NUMERIC(10,4),
	margin VARCHAR(40) CHECK (margin ~ '^[0-9]+(\.[0-9]+)?(,[0-9]+(\.[0-9]+)?){3}$'),
	repeat_count VARCHAR(20) CHECK (repeat_count ~ '^[0-9]+(,[0-9]+){3}$'),
	add_ymd TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
	up_ymd TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
	PRIMARY KEY(report_id,line_no)
);

COMMENT ON TABLE report_layouts IS '座標管理テーブル';
COMMENT ON COLUMN report_layouts.report_id IS '帳票ID';
COMMENT ON COLUMN report_layouts.line_no IS '行番号（出力順）';
COMMENT ON COLUMN report_layouts.item_type IS 'Fフォーマット、Hヘッダー、Bボディ、CS繰り返しはじめ、CE繰り返し終わり、Lライン';
COMMENT ON COLUMN report_layouts.value_type IS '変数か固定値:v変数、f固定';
COMMENT ON COLUMN report_layouts.outvalue IS '変数名、出力値';
COMMENT ON COLUMN report_layouts.x  IS 'x座標（mm）。CSの時は繰り返しブロックの左上';
COMMENT ON COLUMN report_layouts.y  IS 'y座標（mm）。CSの時は繰り返しブロックの左上';
COMMENT ON COLUMN report_layouts.x2 IS 'x座標終点（mm）。CSの時は繰り返しブロックの右下（横の間隔 = x2 - x）';
COMMENT ON COLUMN report_layouts.y2 IS 'y座標終点（mm）。CSの時は繰り返しブロックの右下（縦の間隔 = y2 - y）';
COMMENT ON COLUMN report_layouts.justify IS '均等割り文字数（小数可）';
COMMENT ON COLUMN report_layouts.font_name IS 'フォント種類';
COMMENT ON COLUMN report_layouts.font_size IS 'フォントサイズ（pt）';
COMMENT ON COLUMN report_layouts.format IS '特殊フォーマット（特殊処理用）';
COMMENT ON COLUMN report_layouts.linewidth IS 'ライン幅（mm）';
COMMENT ON COLUMN report_layouts.margin IS 'item_typeFの時の余白（mm）:上,下,左,右';
COMMENT ON COLUMN report_layouts.repeat_count IS 'item_typeCSの時、CS～CEで囲んだ中身を上,下,左,右に何回繰り返すか';
COMMENT ON COLUMN report_layouts.add_ymd IS '作成日時';
COMMENT ON COLUMN report_layouts.up_ymd IS '更新日時';


