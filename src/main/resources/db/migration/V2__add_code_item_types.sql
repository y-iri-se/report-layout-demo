-- =====================================================================
-- V2：QR コード・バーコードの種別（QR / BC）を追加する
--   ・V1 は適用済みなので書き換えず、制約を作り直す（Flyway はファイルのチェックサムを毎回確かめるため）
--   ・このファイルも、一度適用したら二度と書き換えない
-- =====================================================================

-- ① 今の制約を消す（名前は PostgreSQL が自動で付けたもの）
ALTER TABLE report_layouts DROP CONSTRAINT report_layouts_item_type_check;

-- ② QR と BC を足して、同じ名前で作り直す
ALTER TABLE report_layouts ADD CONSTRAINT report_layouts_item_type_check
	CHECK (item_type IN ('F', 'H1', 'H2', 'H3', 'B1', 'B2', 'B3', 'L', 'CS', 'CE', 'QR', 'BC'));

-- ③ コメントを今の使い方に合わせる
COMMENT ON COLUMN report_layouts.item_type IS
	'種別：F=用紙設定 H1〜H3=ヘッダー B1〜B3=ボディ L=線 CS=繰り返し開始 CE=繰り返し終了 QR=QRコード BC=バーコード';
COMMENT ON COLUMN report_layouts.format IS
	'書式：文字は bold（太字）、BC はバーコードの種類（code128 / ean13）';
