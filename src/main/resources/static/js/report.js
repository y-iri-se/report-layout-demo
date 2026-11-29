// =====================================================================
// 帳票出力業務：検索・プレビュー・キャンバス編集・印刷
//
//   考え方：画面の「正」は配列 layouts（DB から取った行の一覧）。
//           キャンバスは layouts を描いた「絵」にすぎない。
//           ドラッグやプロパティ欄で変更したら layouts を書き換え、描き直す。
//   座標は DB と同じ mm で持ち、描くときだけ px に変換する。
//
//   段階5で決めた仕様（PDF 側も同じ計算をする）
//   ・余白   F の margin「上,下,左,右」。部品はすべて（左, 上）だけずらして印字する（印字位置の補正）。
//            「下」「右」は印字できる範囲の終わり。はみ出したら画面で警告する。
//   ・繰り返し CS の (x,y)-(x2,y2) が 1ブロック。間隔は 横 x2-x / 縦 y2-y。
//            repeat_count「上,下,左,右」は、元の1回を含めた回数（'0,10,0,0' なら下に合計10行）。
//   ・均等割り justify は「文字サイズ何文字分の幅」。その幅に文字を均等に並べる（1文字なら中央）。
//            文字が幅より長いときは、縮めずにそのまま出す。
//
//   QR・バーコード（追加機能）
//   ・item_type QR / BC。(x,y)-(x2,y2) が描く範囲。出力値を変換して描く。
//   ・BC の種類は format（code128 / ean13）。
//   ・黒白のマス目はサーバー（ZXing）で作り、画面も PDF も同じマス目を描く。
//       GET /api/codes/matrix?itemType=&format=&value= → { width, height, rows: ["1010…", …] }
//   ・QR は正方形を保つ（範囲の短い辺に合わせる）。バーコードは範囲いっぱいに伸ばす。
//   ・変数（v）は値がまだないので、枠と {name} だけ表示する。
// =====================================================================

// ===== 設定値 =====
// 用紙の大きさ（mm）。用紙設定（F）の format が 'landscape' なら A4 横、それ以外（空）は A4 縦
//   drawContent で毎回、今の用紙設定に合わせて入れ直す
const A4 = { short: 210, long: 297 };
let PAPER_WIDTH_MM = A4.short;
let PAPER_HEIGHT_MM = A4.long;
const SCALE = 3;              // 1mm を何 px で表示するか（210mm → 630px）
const DEFAULT_FONT_PT = 10.5; // フォントサイズ未指定のとき
const SNAP_MM = 0.5;          // ドラッグ・矢印キーで動かす単位
const MAX_ROWS = 100;         // 1つの帳票に登録できる行数の上限（サーバーの SaveLayoutsRequest と同じ）

const TEXT_TYPES = ['H1', 'H2', 'H3', 'B1', 'B2', 'B3'];
const CODE_TYPES = ['QR', 'BC'];   // QR コード・バーコード

const COLOR = {
	ink: '#111',
	variable: '#4f6bed',
	select: '#4f6bed',
	repeat: '#7b5cf0',
	margin: '#c7cde0',
	overflow: '#e5484d',
	muted: '#9ca3af',
};

const COPY_OPACITY = 0.4;     // 繰り返しで増えた分（編集できない）の薄さ

/** DB のフォント名 → ブラウザで使うフォント名 */
const FONT_MAP = {
	'MS明朝': '"MS Mincho", "ＭＳ 明朝", "Yu Mincho", serif',
	'MSゴシック': '"MS Gothic", "ＭＳ ゴシック", "Yu Gothic", sans-serif',
};

// ===== 単位変換などの小さな関数 =====
const mmToPx = mm => (mm ?? 0) * SCALE;
const pxToMm = px => px / SCALE;
const ptToPx = pt => mmToPx(pt * 25.4 / 72);
const snap = mm => Math.round(mm / SNAP_MM) * SNAP_MM;            // 0.5mm 単位に丸める
const round2 = v => Math.round(v * 100) / 100;                       // 小数の誤差を消す
const clamp = (v, min, max) => Math.min(Math.max(v, min), max);
const isText = item => TEXT_TYPES.includes(item.itemType);
const isCode = item => CODE_TYPES.includes(item.itemType);
const toFontFamily = fontName => FONT_MAP[fontName] ?? 'sans-serif';

// ===== 状態 =====
let layouts = [];            // 画面で編集中のレイアウト（登録するまで DB には反映されない）
let selected = null;         // 選択中の行（layouts の要素そのもの）
let currentReportId = null;  // 表示中の帳票ID
let isNew = false;           // 新規作成中で、まだ一度も登録していないか
let dirty = false;           // 未保存の変更があるか

// ===== 画面の部品 =====
const $ = id => document.getElementById(id);
const reportSelect = $('reportSelect');
const searchBtn = $('searchBtn');
const printBtn = $('printBtn');
const emptyMessage = $('emptyMessage');
const dirtyBadge = $('dirtyBadge');
const overflowBadge = $('overflowBadge');
const selectionLabel = $('selectionLabel');
const addTextBtn = $('addTextBtn');
const addLineBtn = $('addLineBtn');     // 横線
const addVLineBtn = $('addVLineBtn');   // 縦線
const addRepeatBtn = $('addRepeatBtn'); // 繰り返し枠
const addQrBtn = $('addQrBtn');
const addBarcodeBtn = $('addBarcodeBtn');
const deleteBtn = $('deleteBtn');
const createBtn = $('createBtn');
const registBtn = $('registBtn');
const toast = $('toast');

// プロパティ欄（キー名は API の JSON の項目名と同じにしてある）
const props = {
	itemType: $('propItemType'),
	valueType: $('propValueType'),
	outValue: $('propOutValue'),
	x: $('propX'),
	y: $('propY'),
	x2: $('propX2'),
	y2: $('propY2'),
	justify: $('propJustify'),
	fontName: $('propFontName'),
	fontSize: $('propFontSize'),
	bold: $('propBold'),          // DB の format = 'bold' に対応
	codeFormat: $('propCodeFormat'),   // DB の format（バーコードの種類）に対応
	linewidth: $('propLinewidth'),
	margin: $('propMargin'),
	orientation: $('propOrientation'),   // DB の format（F のときは用紙の向き）に対応
	repeatCount: $('propRepeatCount'),
};

// 部品の種類ごとに、編集できる項目
const EDITABLE = {
	F: ['orientation', 'margin'],
	L: ['x', 'y', 'x2', 'y2', 'linewidth'],
	CS: ['x', 'y', 'x2', 'y2', 'repeatCount'],
	QR: ['valueType', 'outValue', 'x', 'y', 'x2', 'y2'],
	BC: ['valueType', 'outValue', 'x', 'y', 'x2', 'y2', 'codeFormat'],
	TEXT: ['itemType', 'valueType', 'outValue', 'x', 'y', 'justify', 'fontName', 'fontSize', 'bold'],
};
const editableFields = item => isText(item) ? EDITABLE.TEXT : (EDITABLE[item.itemType] ?? []);

// 空にできない数値項目（空のまま反映すると部品が 0 の位置に飛ぶため）
const REQUIRED_NUMBERS = ['x', 'y', 'x2', 'y2'];

// 「上,下,左,右」形式の入力チェック（DB の CHECK 制約と同じ）
const PATTERNS = {
	margin: /^\d+(\.\d+)?(,\d+(\.\d+)?){3}$/,
	repeatCount: /^\d+(,\d+){3}$/,
};

// ===== Konva の準備 =====
const stage = new Konva.Stage({
	container: 'canvas',
	width: mmToPx(PAPER_WIDTH_MM),
	height: mmToPx(PAPER_HEIGHT_MM),
});
// レイヤー（重ねる順に下から）
//   guideLayer   … 余白の枠。用紙の端が基準なので、ずらさない
//   contentLayer … 帳票の中身。余白の（左, 上）だけレイヤーごとずらす
//   uiLayer      … 選択枠・ハンドル。中身と同じだけずらす（PDF には出ない）
// レイヤーごとずらすので、部品の座標は DB の値のまま描けばよい
const guideLayer = new Konva.Layer();
const contentLayer = new Konva.Layer();
const uiLayer = new Konva.Layer();
stage.add(guideLayer, contentLayer, uiLayer);

// 行（layouts の要素）→ その行を描いた図形。選択枠を描くときに使う
let shapeOf = new Map();

// =====================================================================
// 読み込み
// =====================================================================

/**
 * fetch して JSON を返す。HTTP エラーのときは例外にする
 * サーバーが { errors: [...] } を返していれば、その文を例外のメッセージにする（お知らせにそのまま出せる）
 */
function fetchJson(url, options) {
	return fetch(url, options).then(async res => {
		if (res.ok) return res.json();
		const data = await res.json().catch(() => ({}));
		throw new Error((data.errors ?? [`HTTP ${res.status}`]).join('\n'));
	});
}

/**
 * プルダウン：帳票ID一覧
 * @param selectId 読み込んだあとに選んでおく帳票ID（登録直後など）
 */
function loadReportIds(selectId) {
	return fetchJson('/api/reports')
		.then(ids => {
			reportSelect.innerHTML = '';
			ids.forEach(id => reportSelect.add(new Option(id, id)));
			if (selectId) reportSelect.value = selectId;
			searchBtn.disabled = ids.length === 0;
		})
		.catch(err => {
			console.error('帳票ID一覧の取得に失敗しました', err);
			showMessage('帳票一覧を取得できませんでした');
		});
}

/** 検索ボタン：選んだ帳票を読み込む（未保存の変更があれば確認） */
function searchLayouts() {
	const reportId = reportSelect.value;
	if (!reportId) return;
	if (dirty && !confirm('未保存の変更があります。破棄して読み込みますか？')) return;
	loadLayouts(reportId);
}

/** 指定した帳票のレイアウトを DB から読み込んで描く */
function loadLayouts(reportId) {
	return fetchJson(`/api/reports/${encodeURIComponent(reportId)}/layouts`)
		.then(data => {
			layouts = data;
			selected = null;
			isNew = false;
			currentReportId = data.length > 0 ? reportId : null;
			setDirty(false);
			render();

			if (currentReportId) {
				emptyMessage.style.display = 'none';
			} else {
				showMessage(`帳票 ${reportId} にはレイアウトがありません`);
			}
		})
		.catch(err => {
			console.error('レイアウトの取得に失敗しました', err);
			showMessage('レイアウトを取得できませんでした');
		});
}

function showMessage(text) {
	emptyMessage.textContent = text;
	emptyMessage.style.display = '';
}

// =====================================================================
// 新規作成・登録
// =====================================================================

/** 新規作成：次の帳票IDをもらい、用紙設定（F）だけの白紙から始める */
function createNew() {
	if (dirty && !confirm('未保存の変更があります。破棄して新規作成しますか？')) return;

	fetchJson('/api/reports/next-id')
		.then(({ reportId }) => {
			layouts = [];
			selected = null;
			currentReportId = reportId;
			isNew = true;
			addItem({ itemType: 'F', margin: '10,10,10,10' });   // addItem の中で dirty になる
			selected = null;
			render();

			// プルダウンにも「（新規）」として出しておく
			const option = new Option(`${reportId}（新規）`, reportId);
			reportSelect.add(option);
			reportSelect.value = reportId;
			emptyMessage.style.display = 'none';
			showToast(`帳票 ${reportId} を新規作成しました。部品を追加して「登録」してください\n用紙の向き（A4 縦・横）は、点線の枠（用紙設定）を選ぶと変えられます`);
		})
		.catch(err => {
			console.error('帳票IDの採番に失敗しました', err);
			// 採番の上限（999）を超えたときなどは、サーバーの文をそのまま出す
			showToast(`新しい帳票IDを取得できませんでした\n${err.message}`, 'error');
		});
}

/** 登録：画面のレイアウトをまるごと送り、DB の内容を置き換える */
function saveLayouts() {
	if (!currentReportId) return;

	// 行数の上限：送る前に画面でも止める（サーバーでも同じ上限でチェックしている）
	if (layouts.length > MAX_ROWS) {
		showToast(`登録できませんでした\n1つの帳票に登録できるのは ${MAX_ROWS} 行までです（今は ${layouts.length} 行）`, 'error');
		return;
	}
	registBtn.disabled = true;   // 二重送信を防ぐ

	// 行番号はサーバーで 1 から振り直すので送らない
	const body = { layouts: layouts.map(({ lineNo, ...rest }) => rest) };

	fetch(`/api/reports/${encodeURIComponent(currentReportId)}/layouts`, {
		method: 'PUT',
		headers: { 'Content-Type': 'application/json' },
		body: JSON.stringify(body),
	})
		.then(async res => {
			if (res.ok) return;
			// 入力チェックのエラー（400）は { errors: [...] } で返ってくる
			const data = await res.json().catch(() => ({}));
			throw new Error((data.errors ?? [`HTTP ${res.status}`]).join('\n'));
		})
		.then(() => {
			const reportId = currentReportId;
			showToast(`帳票 ${reportId} を登録しました`, 'success');
			// 行番号が振り直されているので読み込み直す。プルダウンも作り直す
			return loadReportIds(reportId).then(() => loadLayouts(reportId));
		})
		.catch(err => {
			console.error('登録に失敗しました', err);
			showToast(`登録できませんでした\n${err.message}`, 'error');
		})
		.finally(updateButtons);
}

/** 右下にお知らせを数秒表示する（type：'success' / 'error' / 省略） */
let toastTimer;
function showToast(message, type = '') {
	toast.textContent = message;
	toast.className = `toast ${type}`;
	toast.hidden = false;
	clearTimeout(toastTimer);
	toastTimer = setTimeout(() => toast.hidden = true, type === 'error' ? 8000 : 3500);
}

/** 状態に合わせてボタンを押せる・押せないを切り替える */
function updateButtons() {
	const loaded = currentReportId !== null;
	registBtn.disabled = !(loaded && dirty);
	printBtn.disabled = !loaded || isNew;   // 印刷は DB の内容で行うので、未登録の新規は不可
	addTextBtn.disabled = !loaded;
	addLineBtn.disabled = !loaded;
	addVLineBtn.disabled = !loaded;
	addRepeatBtn.disabled = !loaded;
	addQrBtn.disabled = !loaded;
	addBarcodeBtn.disabled = !loaded;
}

// =====================================================================
// 描画
// =====================================================================

/** 全部描き直す（中身 → 選択枠 → プロパティ欄） */
function render() {
	drawContent();
	drawSelection();
	updatePanel();
}

/** 帳票の中身を描く */
function drawContent() {
	// 用紙の向きに合わせて、用紙（キャンバス）の大きさを決め直す
	const landscape = layouts.find(item => item.itemType === 'F')?.format === 'landscape';
	PAPER_WIDTH_MM = landscape ? A4.long : A4.short;
	PAPER_HEIGHT_MM = landscape ? A4.short : A4.long;
	stage.size({ width: mmToPx(PAPER_WIDTH_MM), height: mmToPx(PAPER_HEIGHT_MM) });

	guideLayer.destroyChildren();
	contentLayer.destroyChildren();
	shapeOf = new Map();

	// 余白の補正：中身と選択枠のレイヤーを（左, 上）だけずらす
	const margin = getMargin();
	contentLayer.position({ x: mmToPx(margin.left), y: mmToPx(margin.top) });
	uiLayer.position(contentLayer.position());

	// 繰り返しの中にいる間は、ブロック（CS と中身）を覚えておき、CE でまとめて増やす
	let block = null;

	layouts.forEach(item => {
		switch (item.itemType) {
			case 'F':
				drawMarginGuide(item, margin);
				break;
			case 'CS':
				drawRepeatBlock(item);
				block = { cs: item, items: [] };
				break;
			case 'CE':
				if (block) drawRepeatCopies(block);
				block = null;
				break;
			default:   // L / H1〜H3 / B1〜B3 / QR / BC
				register(shapeFor(item), item, true);
				block?.items.push(item);
		}
	});
	if (block) drawRepeatCopies(block);   // CE がまだない（編集途中）ときも、増えた分を見せる

	checkOverflow(margin);
}

/** F の margin（上,下,左,右）を数値で返す。未設定・形式違いなら全部 0 */
function getMargin() {
	const f = layouts.find(item => item.itemType === 'F');
	if (!f?.margin || !PATTERNS.margin.test(f.margin)) {
		return { top: 0, bottom: 0, left: 0, right: 0 };
	}
	const [top, bottom, left, right] = f.margin.split(',').map(Number);
	return { top, bottom, left, right };
}

/** F：印字できる範囲（余白の内側）を薄い点線で表示する。動かせない */
function drawMarginGuide(item, margin) {
	register(new Konva.Rect({
		x: mmToPx(margin.left),
		y: mmToPx(margin.top),
		width: mmToPx(PAPER_WIDTH_MM - margin.left - margin.right),
		height: mmToPx(PAPER_HEIGHT_MM - margin.top - margin.bottom),
		stroke: COLOR.margin,
		strokeWidth: 1,
		dash: [2, 4],
		fillEnabled: false,   // 枠線の上だけクリックできる（中身の部品をクリックできるように）
		hitStrokeWidth: 8,
	}), item, false, guideLayer);
}

/** 部品の種類に合った図形を作る（繰り返しで増える分も同じ関数で作る） */
function shapeFor(item, dx = 0, dy = 0) {
	if (item.itemType === 'L') return lineShape(item, dx, dy);
	if (isCode(item)) return codeShape(item, dx, dy);
	return textShape(item, dx, dy);
}

/** L：(x, y) から (x2, y2) への線。dx, dy（mm）は繰り返しでずらす量 */
function lineShape(item, dx = 0, dy = 0) {
	return new Konva.Line({
		points: [
			mmToPx(item.x + dx), mmToPx(item.y + dy),
			mmToPx(item.x2 + dx), mmToPx(item.y2 + dy),
		],
		stroke: COLOR.ink,
		strokeWidth: item.linewidth ? mmToPx(item.linewidth) : 1,
		lineCap: 'square',
		hitStrokeWidth: 10,   // 細い線でもつかみやすくする
	});
}

/** H / B：文字。変数（v）は {name} のように括弧付き・色違いで表示 */
function textShape(item, dx = 0, dy = 0) {
	const isVariable = item.valueType === 'v';
	const fontSize = ptToPx(item.fontSize ?? DEFAULT_FONT_PT);

	const shape = new Konva.Text({
		x: mmToPx(item.x + dx),
		y: mmToPx(item.y + dy),
		text: isVariable ? `{${item.outValue ?? ''}}` : (item.outValue ?? ''),
		fontSize,
		fontFamily: toFontFamily(item.fontName),
		fontStyle: item.format === 'bold' ? 'bold' : 'normal',
		fill: isVariable ? COLOR.variable : COLOR.ink,
	});
	applyJustify(shape, item.justify, fontSize);
	return shape;
}

/**
 * 均等割り：「文字サイズ × justify」の幅に、文字を均等に並べる
 *   ・2文字以上 … 文字と文字の間を広げる（あまった幅 ÷ すき間の数）
 *   ・1文字     … 幅の中央に置く
 *   ・幅より長い … 何もしない（縮めない）
 */
function applyJustify(shape, justify, fontSizePx) {
	const chars = Array.from(shape.text());   // 「𠮷」のような文字も 1文字と数える
	if (!justify || justify <= 0 || chars.length === 0) return;

	const room = fontSizePx * justify - shape.measureSize(shape.text()).width;   // あまった幅
	if (room <= 0) return;

	if (chars.length === 1) {
		shape.x(shape.x() + room / 2);
	} else {
		shape.letterSpacing(room / (chars.length - 1));
	}
}

// ===== QR・バーコード =====

// サーバーで作ったマス目を覚えておく（同じ値で何度も問い合わせないため）
//   キー「種類|形式|値」→ { status: 'loading' | 'ok' | 'error', matrix, message }
const codeCache = new Map();

/** バーコードの種類（未設定なら CODE128）。QR は種類なし */
const codeFormatOf = item => item.itemType === 'BC' ? (item.format ?? 'code128') : '';

/**
 * マス目をサーバーに問い合わせる。結果が届いたら描き直す
 * すでに問い合わせ済みなら、覚えている結果をそのまま返す
 */
function requestCode(item) {
	const key = [item.itemType, codeFormatOf(item), item.outValue].join('|');
	if (codeCache.has(key)) return codeCache.get(key);

	const entry = { status: 'loading' };
	codeCache.set(key, entry);

	const params = new URLSearchParams({ itemType: item.itemType, format: codeFormatOf(item), value: item.outValue });
	fetchJson(`/api/codes/matrix?${params}`)
		.then(matrix => {
			entry.status = 'ok';
			entry.matrix = matrix;
		})
		.catch(err => {
			entry.status = 'error';
			entry.message = err.message;   // 例：JAN の桁数が違う
		})
		.finally(() => {
			drawContent();
			drawSelection();
		});
	return entry;
}

/**
 * QR / BC：(x, y)-(x2, y2) の範囲に、黒いマスを並べて描く
 *   ・QR は正方形を保つ（範囲の短い辺に合わせる）
 *   ・バーコードは横はマスの数で割り、縦は範囲いっぱい（マス目が 1行なので）
 *   ・マス目がまだ届いていない・変換できない・変数のときは、点線の枠と説明を出す
 */
function codeShape(item, dx = 0, dy = 0) {
	const width = Math.max(mmToPx(item.x2 - item.x), 1);
	const height = Math.max(mmToPx(item.y2 - item.y), 1);
	const group = new Konva.Group({ x: mmToPx(item.x + dx), y: mmToPx(item.y + dy) });

	// クリック・ドラッグ用の透明な面（マスのすき間をつかんでも選べるように）
	group.add(new Konva.Rect({ width, height, fill: 'rgba(0, 0, 0, 0)' }));

	const note = (text, color) => {
		group.add(new Konva.Rect({ width, height, stroke: color, strokeWidth: 1, dash: [4, 3], listening: false }));
		group.add(new Konva.Text({
			width, height, text, fontSize: 11, fill: color, padding: 2,
			align: 'center', verticalAlign: 'middle', listening: false,
		}));
		return group;
	};

	if (item.valueType === 'v') return note(`{${item.outValue ?? ''}}`, COLOR.variable);
	if (!item.outValue) return note('出力値を入力', COLOR.muted);

	const entry = requestCode(item);
	if (entry.status === 'loading') return note('作成中…', COLOR.muted);
	if (entry.status === 'error') return note(`変換できません\n${entry.message}`, COLOR.overflow);

	const { width: cols, height: rows, rows: lines } = entry.matrix;
	let cellW = width / cols;
	let cellH = height / rows;
	if (item.itemType === 'QR') cellW = cellH = Math.min(cellW, cellH);

	// マスの数が多いので、四角を 1個ずつ図形にせず、まとめて 1つの図形として描く
	group.add(new Konva.Shape({
		sceneFunc: (ctx, shape) => {
			ctx.beginPath();
			lines.forEach((line, r) => {
				for (let c = 0; c < line.length; c++) {
					if (line[c] === '1') ctx.rect(c * cellW, r * cellH, cellW, cellH);
				}
			});
			ctx.fillShape(shape);
		},
		fill: COLOR.ink,
		listening: false,
	}));
	return group;
}

/** CS：繰り返しブロックの範囲を点線の四角で表示し、回数をラベルで出す */
function drawRepeatBlock(item) {
	register(repeatRect(item), item, true);

	const label = repeatLabel(item.repeatCount);
	if (label) {
		const text = new Konva.Text({
			x: mmToPx(item.x2) + 4,   // ふだんは枠の右外に出す
			y: mmToPx(item.y),
			text: label,
			fontSize: 11,
			fill: COLOR.repeat,
			name: 'label',      // はみ出しチェックの対象外にする目印
			listening: false,   // クリックやドラッグの対象にしない
		});
		contentLayer.add(text);

		// 用紙の右端で切れてしまうときは、枠の内側の右上に置き直す
		if (text.getClientRect().x + text.width() > stage.width()) {
			text.position({ x: mmToPx(item.x2) - text.width() - 4, y: mmToPx(item.y) + 2 });
		}
	}
}

function repeatRect(item, dx = 0, dy = 0) {
	return new Konva.Rect({
		x: mmToPx(item.x + dx),
		y: mmToPx(item.y + dy),
		width: mmToPx(item.x2 - item.x),
		height: mmToPx(item.y2 - item.y),
		stroke: COLOR.repeat,
		strokeWidth: 1,
		dash: [6, 4],
		fill: 'rgba(123, 92, 240, 0.06)',
	});
}

/**
 * 繰り返しで増える分を描く（元の位置 = 0行目・0列目 は描き済みなので飛ばす）
 * 増えた分は薄く表示し、クリックできないようにする（編集は元の部品で行う）
 */
function drawRepeatCopies({ cs, items }) {
	const pitchX = cs.x2 - cs.x;   // 横の間隔
	const pitchY = cs.y2 - cs.y;   // 縦の間隔
	if (!(pitchX > 0 && pitchY > 0)) return;

	const { rows, cols } = repeatRange(cs.repeatCount);
	rows.forEach(row => cols.forEach(col => {
		if (row === 0 && col === 0) return;
		const dx = col * pitchX;
		const dy = row * pitchY;

		const copies = [repeatRect(cs, dx, dy)];
		items.forEach(item => copies.push(shapeFor(item, dx, dy)));
		copies.forEach(shape => {
			shape.setAttrs({ opacity: COPY_OPACITY, listening: false });
			contentLayer.add(shape);
		});
	}));
}

/**
 * repeatCount（上,下,左,右）→ 何行目・何列目に描くかの一覧
 *   回数は「元の1回を含める」ので、下に 10 なら 0〜9 行目、上に 3 なら -2〜0 行目
 *   例：'0,10,0,0' → rows = [0,1,…,9]、cols = [0]
 */
function repeatRange(repeatCount) {
	let [up, down, left, right] = [0, 0, 0, 0];
	if (repeatCount && PATTERNS.repeatCount.test(repeatCount)) {
		[up, down, left, right] = repeatCount.split(',').map(Number);
	}
	const range = (back, forward) => {
		const list = [];
		for (let i = -Math.max(back - 1, 0); i <= Math.max(forward - 1, 0); i++) list.push(i);
		return list;
	};
	return { rows: range(up, down), cols: range(left, right) };
}

/** repeatCount（上,下,左,右）→「↓×10」のような表示 */
function repeatLabel(repeatCount) {
	if (!repeatCount || !PATTERNS.repeatCount.test(repeatCount)) return '';
	const [up, down, left, right] = repeatCount.split(',').map(Number);
	return [
		up ? `↑×${up}` : '',
		down ? `↓×${down}` : '',
		left ? `←×${left}` : '',
		right ? `→×${right}` : '',
	].filter(s => s).join(' ');
}

/**
 * 余白の「下」「右」を超えて印字される部品がないか調べる
 * はみ出していたら、余白の枠を赤くしてバッジを出す（登録はできる）
 */
function checkOverflow(margin) {
	const limitX = mmToPx(PAPER_WIDTH_MM - margin.right);
	const limitY = mmToPx(PAPER_HEIGHT_MM - margin.bottom);
	const TOLERANCE = 1;   // 線の太さ程度の誤差は許す（px）

	const over = contentLayer.getChildren(shape => shape.name() !== 'label').some(shape => {
		const box = shape.getClientRect();   // 余白でずらしたあとの、用紙上の位置
		return box.x + box.width > limitX + TOLERANCE || box.y + box.height > limitY + TOLERANCE;
	});

	overflowBadge.hidden = !over;
	guideLayer.getChildren().forEach(guide => guide.stroke(over ? COLOR.overflow : COLOR.margin));
}

/**
 * 図形をレイヤーに追加し、選択・ドラッグできるようにする
 * @param draggable true ならドラッグで移動できる
 * @param layer     追加先（省略時は中身のレイヤー）
 */
function register(shape, item, draggable, layer = contentLayer) {
	shapeOf.set(item, shape);
	shape.draggable(draggable);

	// 押した瞬間に選択（ドラッグを始めたときにも選択される）
	shape.on('mousedown touchstart', () => select(item));

	shape.on('mouseenter', () => stage.container().style.cursor = draggable ? 'move' : 'pointer');
	shape.on('mouseleave', () => stage.container().style.cursor = 'default');

	if (draggable) {
		let start;
		shape.on('dragstart', () => {
			start = shape.position();
			uiLayer.hide();   // ドラッグ中は選択枠を隠す（古い位置に残るため）
		});
		shape.on('dragend', () => {
			const dx = pxToMm(shape.x() - start.x);
			const dy = pxToMm(shape.y() - start.y);
			// dragend の処理が終わってから描き直す（ドラッグ中の図形をすぐ消さないため）
			setTimeout(() => moveItem(item, dx, dy));
		});
	}
	layer.add(shape);
}

// =====================================================================
// 選択
// =====================================================================

function select(item) {
	selected = item;
	drawSelection();
	updatePanel();
}

/** 選択中の部品を囲む枠と、形を変えるハンドルを描く */
function drawSelection() {
	uiLayer.destroyChildren();
	uiLayer.show();
	if (!selected) return;

	const shape = shapeOf.get(selected);
	if (!shape) return;

	if (selected.itemType === 'L') {
		drawLineHandles(selected);
		return;
	}

	// 文字・余白枠・繰り返し枠：外側を囲む
	// getClientRect は用紙上の位置なので、uiLayer をずらした分を引いて uiLayer の中の位置にする
	const box = shape.getClientRect();
	const offset = uiLayer.position();
	const outline = new Konva.Rect({
		x: box.x - offset.x - 3,
		y: box.y - offset.y - 3,
		width: box.width + 6,
		height: box.height + 6,
		stroke: COLOR.select,
		strokeWidth: 1.5,
		dash: [4, 3],
		listening: false,
	});
	uiLayer.add(outline);

	// 繰り返し枠・QR・バーコードは、右下の □ で大きさを変えられる
	if (selected.itemType === 'CS' || isCode(selected)) {
		drawResizeHandle(selected, outline);
	}
}

/**
 * 線：両端の ○ をドラッグすると、その端だけ動く
 *   ・帳票の線はほとんどが横線・縦線なので、標準では水平か垂直に吸い付く
 *     （もう一方の端から見て、横に大きく動かしたら水平、縦に大きく動かしたら垂直）
 *   ・Shift を押しながらドラッグすると、好きな角度で引ける
 */
function drawLineHandles(item) {
	[['x', 'y', 'x2', 'y2'], ['x2', 'y2', 'x', 'y']].forEach(([kx, ky, ox, oy]) => {
		const handle = new Konva.Circle({
			x: mmToPx(item[kx]),
			y: mmToPx(item[ky]),
			radius: 5,
			fill: '#fff',
			stroke: COLOR.select,
			strokeWidth: 2,
			draggable: true,
		});
		handle.on('mouseenter', () => stage.container().style.cursor = 'crosshair');
		handle.on('mouseleave', () => stage.container().style.cursor = 'default');
		handle.on('dragmove', e => {
			item[kx] = snap(clamp(pxToMm(handle.x()), 0, PAPER_WIDTH_MM));
			item[ky] = snap(clamp(pxToMm(handle.y()), 0, PAPER_HEIGHT_MM));
			// 水平・垂直に吸い付ける（Shift を押している間は好きな角度）
			if (!e.evt?.shiftKey) {
				const dx = Math.abs(item[kx] - item[ox]);
				const dy = Math.abs(item[ky] - item[oy]);
				if (dx >= dy) {
					item[ky] = item[oy];   // 横に大きい → 水平線（y をもう一方の端にそろえる）
				} else {
					item[kx] = item[ox];   // 縦に大きい → 垂直線（x をもう一方の端にそろえる）
				}
			}
			handle.position({ x: mmToPx(item[kx]), y: mmToPx(item[ky]) });  // 0.5mm と水平・垂直に吸着
			drawContent();    // 線だけ描き直す（ハンドルは uiLayer なので消えない）
			updatePanel();
		});
		handle.on('dragend', () => {
			setDirty(true);
			setTimeout(render);
		});
		uiLayer.add(handle);
	});
}

/**
 * 右下の □ をドラッグすると (x2, y2) が変わる
 *   繰り返し枠なら繰り返しの間隔、QR・バーコードなら描く範囲が変わる
 */
function drawResizeHandle(item, outline) {
	const SIZE = 9;
	const handle = new Konva.Rect({
		x: mmToPx(item.x2) - SIZE / 2,
		y: mmToPx(item.y2) - SIZE / 2,
		width: SIZE,
		height: SIZE,
		fill: '#fff',
		stroke: COLOR.select,
		strokeWidth: 2,
		draggable: true,
	});
	handle.on('mouseenter', () => stage.container().style.cursor = 'nwse-resize');
	handle.on('mouseleave', () => stage.container().style.cursor = 'default');
	handle.on('dragmove', () => {
		// 最低 1mm の大きさは残す
		item.x2 = snap(clamp(pxToMm(handle.x() + SIZE / 2), item.x + 1, PAPER_WIDTH_MM));
		item.y2 = snap(clamp(pxToMm(handle.y() + SIZE / 2), item.y + 1, PAPER_HEIGHT_MM));
		handle.position({ x: mmToPx(item.x2) - SIZE / 2, y: mmToPx(item.y2) - SIZE / 2 });
		outline.size({ width: mmToPx(item.x2 - item.x) + 6, height: mmToPx(item.y2 - item.y) + 6 });
		drawContent();
		updatePanel();
	});
	handle.on('dragend', () => {
		setDirty(true);
		setTimeout(render);
	});
	uiLayer.add(handle);
}

// 何もないところをクリックしたら選択解除
stage.on('mousedown touchstart', e => {
	if (e.target === stage) select(null);
});

// =====================================================================
// 変更
// =====================================================================

/** 部品を dx, dy（mm）だけ動かす。線・繰り返し枠は終点も一緒に動く */
function moveItem(item, dx, dy) {
	if (item.itemType === 'F') return;
	dx = snap(dx);
	dy = snap(dy);
	if (dx === 0 && dy === 0) {
		render();
		return;
	}
	['x', 'x2'].forEach(k => { if (item[k] != null) item[k] = round2(item[k] + dx); });
	['y', 'y2'].forEach(k => { if (item[k] != null) item[k] = round2(item[k] + dy); });
	setDirty(true);
	render();
}

/**
 * その部品が入っている繰り返し枠を探す
 *   繰り返されるのは「CS の行と CE の行の間に並んでいる部品」なので、行の並び順で判断する
 *   ・CS（繰り返し枠）そのものを渡したときは、その枠
 *   ・ほかの部品は、自分より前を見て、CE より先に CS が見つかれば、その枠の中
 * @return { cs, csIndex, ceIndex, count }（count = 枠の中の部品の数）。枠の外なら null
 */
function repeatBlockOf(item) {
	const index = item ? layouts.indexOf(item) : -1;
	if (index < 0) return null;

	let csIndex = -1;
	if (item.itemType === 'CS') {
		csIndex = index;
	} else {
		for (let i = index - 1; i >= 0; i--) {
			if (layouts[i].itemType === 'CE') return null;   // 先に枠の終わりがある → 枠の外
			if (layouts[i].itemType === 'CS') { csIndex = i; break; }
		}
	}
	if (csIndex < 0) return null;

	let ceIndex = layouts.findIndex((it, i) => i > csIndex && it.itemType === 'CE');
	if (ceIndex < 0) ceIndex = layouts.length;   // CE がまだない（編集途中）ときは最後まで
	return { cs: layouts[csIndex], csIndex, ceIndex, count: ceIndex - csIndex - 1 };
}

/**
 * 部品を追加して選択する（行番号は登録時に振り直すので null）
 *   ・繰り返し枠か、枠の中の部品を選んでいるときは、その枠の中（CE の直前）に入れる → 繰り返される
 *   ・それ以外は一番後ろ（枠の外）に入れる
 */
function addItem(item, block = repeatBlockOf(selected)) {
	const newItem = {
		lineNo: null, itemType: null, valueType: null, outValue: null,
		x: null, x2: null, y: null, y2: null, justify: null,
		fontName: null, fontSize: null, format: null, linewidth: null,
		margin: null, repeatCount: null,
		...item,
	};
	if (block) {
		layouts.splice(block.ceIndex, 0, newItem);
	} else {
		layouts.push(newItem);
	}
	selected = newItem;
	setDirty(true);
	render();
}

// ----- 追加ボタン：枠の中に入れるときは、枠の 1行目に収まる位置・大きさにする -----

function addText() {
	const block = repeatBlockOf(selected);
	if (block) {
		const { cs, count } = block;
		addItem({
			itemType: 'B1', valueType: 'f', outValue: '新しい文字',
			x: Math.min(cs.x + 2 + count * 30, cs.x2 - 10), y: cs.y + 1.5,   // 横に 30mm ずつ並べる
			fontName: 'MS明朝', fontSize: DEFAULT_FONT_PT,
		}, block);
		return;
	}
	const offset = (layouts.length % 10) * 5;   // 続けて追加しても重ならないように少しずらす
	addItem({
		itemType: 'H1', valueType: 'f', outValue: '新しい文字',
		x: 20, y: 40 + offset, fontName: 'MS明朝', fontSize: DEFAULT_FONT_PT,
	}, null);
}

/** 横線：長さ 60mm。枠の中なら、枠の下の辺に沿った区切り線（明細の行の下線） */
function addLine() {
	const block = repeatBlockOf(selected);
	if (block) {
		const { cs } = block;
		addItem({ itemType: 'L', x: cs.x, y: cs.y2, x2: cs.x2, y2: cs.y2, linewidth: 0.1 }, block);
		return;
	}
	const offset = (layouts.length % 10) * 5;
	addItem({ itemType: 'L', x: 20, y: 50 + offset, x2: 80, y2: 50 + offset, linewidth: 0.3 }, null);
}

/** 縦線：長さ 40mm（続けて追加しても重ならないよう、横に少しずつずらす）。枠の中なら、枠の高さの縦線 */
function addVLine() {
	const block = repeatBlockOf(selected);
	if (block) {
		const { cs, count } = block;
		const x = Math.min(cs.x + 20 + count * 5, cs.x2);
		addItem({ itemType: 'L', x, y: cs.y, x2: x, y2: cs.y2, linewidth: 0.1 }, block);
		return;
	}
	const offset = (layouts.length % 10) * 5;
	addItem({ itemType: 'L', x: 20 + offset, y: 50, x2: 20 + offset, y2: 90, linewidth: 0.3 }, null);
}

/** QR コード：25mm 四方。枠の中なら、枠の高さに収まる大きさ */
function addQr() {
	const block = repeatBlockOf(selected);
	if (block) {
		const { cs } = block;
		const size = Math.max(Math.min(cs.y2 - cs.y - 1, 25), 3);
		addItem({
			itemType: 'QR', valueType: 'f', outValue: 'https://example.com',
			x: cs.x + 2, y: cs.y + 0.5, x2: cs.x + 2 + size, y2: cs.y + 0.5 + size,
		}, block);
		return;
	}
	const offset = (layouts.length % 10) * 5;
	addItem({
		itemType: 'QR', valueType: 'f', outValue: 'https://example.com',
		x: 20, y: 60 + offset, x2: 45, y2: 85 + offset,
	}, null);
}

/** バーコード：CODE128、幅 60mm × 高さ 15mm（QR と続けて追加しても重ならないよう右に置く）。枠の中なら枠の高さに収める */
function addBarcode() {
	const block = repeatBlockOf(selected);
	if (block) {
		const { cs } = block;
		addItem({
			itemType: 'BC', valueType: 'f', outValue: '1234567890', format: 'code128',
			x: cs.x + 2, y: cs.y + 0.5, x2: Math.min(cs.x + 42, cs.x2), y2: Math.max(cs.y2 - 0.5, cs.y + 1.5),
		}, block);
		return;
	}
	const offset = (layouts.length % 10) * 5;
	addItem({
		itemType: 'BC', valueType: 'f', outValue: '1234567890', format: 'code128',
		x: 55, y: 60 + offset, x2: 115, y2: 75 + offset,
	}, null);
}

/**
 * 繰り返し枠（CS と CE の組）を追加する
 *   ・枠は 幅 140mm × 高さ 8mm（＝1行 8mm）、下に 5回
 *   ・繰り返しの入れ子はできないので、どこを選んでいても一番後ろ（ほかの枠の外）に追加する
 *   ・追加した枠を選んだ状態になるので、続けて「＋ 文字」などを押すと枠の中に入る
 */
function addRepeat() {
	const offset = (layouts.length % 10) * 5;
	const cs = {
		lineNo: null, itemType: 'CS', valueType: null, outValue: null,
		x: 10, y: 60 + offset, x2: 150, y2: 68 + offset, justify: null,
		fontName: null, fontSize: null, format: null, linewidth: null,
		margin: null, repeatCount: '0,5,0,0',
	};
	const ce = { ...cs, itemType: 'CE', x: null, y: null, x2: null, y2: null, repeatCount: null };
	layouts.push(cs, ce);
	selected = cs;
	setDirty(true);
	render();
	showToast('繰り返し枠を追加しました。枠を選んだまま「＋ 文字」などを押すと、枠の中（繰り返される側）に入ります');
}

/** 選択中の部品を削除。CS（繰り返し開始）を消すときは対応する CE も消す */
function deleteSelected() {
	if (!selected || selected.itemType === 'F') return;

	const index = layouts.indexOf(selected);
	if (selected.itemType === 'CS') {
		const ceIndex = layouts.findIndex((it, i) => i > index && it.itemType === 'CE');
		if (ceIndex >= 0) layouts.splice(ceIndex, 1);   // 後ろから消すので index はずれない
	}
	layouts.splice(index, 1);

	selected = null;
	setDirty(true);
	render();
}

function setDirty(value) {
	dirty = value;
	dirtyBadge.hidden = !value;
	updateButtons();
}

// =====================================================================
// プロパティ欄
// =====================================================================

/** 選択中の部品の値を表示し、種類に合わない項目は入力不可にする */
function updatePanel() {
	const allowed = selected ? editableFields(selected) : [];

	Object.entries(props).forEach(([key, input]) => {
		const enabled = allowed.includes(key);
		input.disabled = !enabled;
		input.classList.remove('invalid');

		if (key === 'bold') {
			input.checked = enabled && selected.format === 'bold';
		} else if (key === 'codeFormat') {
			input.value = enabled ? codeFormatOf(selected) : '';
		} else if (key === 'orientation') {
			input.value = enabled ? (selected.format === 'landscape' ? 'landscape' : 'portrait') : '';
		} else if (key === 'itemType') {
			// 文字のときだけ種別を表示する（線・繰り返し枠などは選択肢にないので空にする）
			input.value = enabled ? selected.itemType : '';
		} else {
			input.value = enabled ? (selected[key] ?? '') : '';
		}
	});

	updateSelectionLabel();
	deleteBtn.disabled = !selected || selected.itemType === 'F';
}

function updateSelectionLabel() {
	if (!selected) {
		selectionLabel.textContent = '未選択';
		selectionLabel.classList.add('muted');
		return;
	}
	const names = { F: '用紙設定', L: '線', CS: '繰り返し枠', CE: '繰り返し終了', QR: 'QR コード', BC: 'バーコード' };
	const name = names[selected.itemType] ?? `文字（${selected.itemType}）`;
	// 繰り返し枠の中の部品には「・繰り返し」を付けて、繰り返される側だと分かるようにする
	const inRepeat = selected.itemType !== 'CS' && repeatBlockOf(selected);
	selectionLabel.textContent = inRepeat ? `${name}・繰り返し` : name;
	selectionLabel.classList.remove('muted');
}

/** プロパティ欄で入力された値を、選択中の部品に反映する */
function applyProp(key, input) {
	if (!selected) return;

	if (key === 'bold') {
		selected.format = input.checked ? 'bold' : null;
	} else if (key === 'codeFormat') {
		selected.format = input.value;   // バーコードの種類も format に入れる
	} else if (key === 'orientation') {
		// 用紙の向きも format に入れる（縦は空にする＝今までのデータと同じ扱い）
		selected.format = input.value === 'landscape' ? 'landscape' : null;
	} else if (input.type === 'number') {
		if (input.value === '') {
			if (REQUIRED_NUMBERS.includes(key)) return;   // 入力途中で空のときは反映しない
			selected[key] = null;
		} else {
			const value = Number(input.value);
			if (Number.isNaN(value)) return;
			selected[key] = value;
		}
	} else if (PATTERNS[key]) {
		const value = input.value.trim();
		const ok = value === '' || PATTERNS[key].test(value);
		input.classList.toggle('invalid', !ok);
		if (!ok) return;                                  // 形式が正しくなるまで反映しない
		selected[key] = value === '' ? null : value;
	} else {
		selected[key] = input.value === '' ? null : input.value;
	}

	setDirty(true);
	drawContent();
	drawSelection();
	updateSelectionLabel();
}

// 入力欄のイベント登録（select・チェックボックスは change、それ以外は入力のたびに input）
Object.entries(props).forEach(([key, input]) => {
	const event = (input.tagName === 'SELECT' || input.type === 'checkbox') ? 'change' : 'input';
	input.addEventListener(event, () => applyProp(key, input));
});

// =====================================================================
// 印刷（子ウィンドウで PDF をプレビュー）
// =====================================================================

function openPdfPreview() {
	if (!currentReportId || isNew) return;
	if (dirty && !confirm('未保存の変更は PDF に反映されません（印刷は登録済みの内容で行います）。印刷しますか？')) {
		return;
	}

	// 第2引数の名前が同じなら、2回目以降は同じ子ウィンドウを再利用する
	const child = window.open(
		`/reports/${encodeURIComponent(currentReportId)}/pdf`,
		'reportPdfPreview',
		'width=900,height=1000,resizable=yes,scrollbars=yes');

	if (!child) {
		alert('ポップアップがブロックされました。ブラウザの設定で許可してください。');
		return;
	}
	child.focus();
}

// =====================================================================
// キーボード操作
// =====================================================================

document.addEventListener('keydown', e => {
	if (!selected) return;
	// 入力欄に文字を打っているときは、キャンバスの操作にしない
	if (['INPUT', 'SELECT', 'TEXTAREA'].includes(document.activeElement.tagName)) return;

	if (e.key === 'Delete' || e.key === 'Backspace') {
		e.preventDefault();
		deleteSelected();
		return;
	}

	const step = e.shiftKey ? 5 : SNAP_MM;
	const moves = {
		ArrowLeft: [-step, 0],
		ArrowRight: [step, 0],
		ArrowUp: [0, -step],
		ArrowDown: [0, step],
	};
	if (moves[e.key]) {
		e.preventDefault();   // 画面がスクロールしないように
		moveItem(selected, ...moves[e.key]);
	}
});

// 未保存のままページを離れようとしたら確認する
window.addEventListener('beforeunload', e => {
	if (dirty) {
		e.preventDefault();
		e.returnValue = '';
	}
});

// =====================================================================
// イベント登録・初期表示
// =====================================================================

searchBtn.addEventListener('click', searchLayouts);
printBtn.addEventListener('click', openPdfPreview);
addTextBtn.addEventListener('click', addText);
addLineBtn.addEventListener('click', addLine);
addVLineBtn.addEventListener('click', addVLine);
addRepeatBtn.addEventListener('click', addRepeat);
addQrBtn.addEventListener('click', addQr);
addBarcodeBtn.addEventListener('click', addBarcode);
deleteBtn.addEventListener('click', deleteSelected);
createBtn.addEventListener('click', createNew);
registBtn.addEventListener('click', saveLayouts);

loadReportIds();
render();
updateButtons();
