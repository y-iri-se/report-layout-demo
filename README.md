# 帳票出力業務デモ（report-layout-demo）

帳票（PDF）のレイアウトを、ブラウザ上で **見ながら編集・登録・印刷** できる Web アプリです。
以前の業務で担当していた「帳票レイアウトを DB で管理し、PDF を出力する機能」を、個人開発として小さく作り直しました。

**▶ デモ：https://report-layout-demo.onrender.com/reports**

> - 無料プランで動かしているため、しばらく使われていないと止まります。**最初に開いたときは、起動まで 1 分ほどかかります。**
> - ログインはありません。誰が編集しても、アプリが起動し直すたびにサンプルの状態（帳票 001〜003）に戻ります。

![編集画面](docs/images/editor.jpg)

### サンプル帳票（PDF 出力）
実務でよく使う帳票を参考に、このデモ用に作ったオリジナルのレイアウトです。会社名・住所・番号・口座・URL はすべて架空のものです。
`{itemName}` のような `{ }` 付きの項目は「変数」で、実際の運用では別のデータの値が入る場所です（このデモでは名前を表示します）。

| 001 請求書（A4 縦） | 002 社員名簿（A4 横） | 003 宛名ラベル（A4 縦・10面） |
|---|---|---|
| ![001 請求書](docs/images/pdf_001.png) | ![002 社員名簿](docs/images/pdf_002.png) | ![003 宛名ラベル](docs/images/pdf_003.png) |
| 明細 12 行の繰り返し、小計・消費税・合計、QR コード（支払い用 URL）、CODE128（請求番号）、均等割りの見出し | A4 横の用紙に 9 列 × 18 行の一覧表（繰り返し）、均等割りの見出し | 上下左右の繰り返し（2列 × 5段）、余白の補正でラベル用紙の面に合わせる |

---

## できること

| 機能 | 内容 |
|---|---|
| 検索・プレビュー | 帳票を選ぶと、DB のレイアウトを A4 の用紙の上に描く |
| キャンバス編集 | 文字・線・繰り返し枠・QR・バーコードを、ドラッグ（0.5mm 単位）や矢印キー、右のプロパティ欄で編集。追加・削除もできる |
| 登録 | 編集した内容を DB に保存。入力の誤りは「2行目：フォントサイズ：…」のように行番号付きで表示 |
| 新規作成 | 次の帳票 ID（001〜999）を自動で振って、白紙から作る |
| 印刷 | 登録済みのレイアウトから PDF を作り、別ウィンドウで表示 |
| 用紙の向き | 用紙設定（F）で A4 縦・A4 横を切り替え。画面の用紙も PDF も、向きに合わせて変わる |
| 余白 | 用紙設定（F）の余白「上,下,左,右」だけ、全体の印字位置をずらす。はみ出すと画面で警告 |
| 繰り返し | 繰り返し枠（CS〜CE）の中身を、枠の大きさずつずらして上下左右に並べる（明細行など） |
| 均等割り | 「文字サイズ何文字分の幅」に、文字を均等に並べる（例：「名　　前」） |
| 変数 | 値の種類が「変数」の項目は `{name}` のように表示（値の差し込みは今回は対象外） |
| QR コード・バーコード | 出力値を QR コード、CODE128、JAN（EAN-13）に変換して描く |

画面と PDF は **同じ計算** で描いているので、プレビューと印刷結果の位置が一致します。

---

## 使っている技術

| 分類 | 技術 |
|---|---|
| 言語・フレームワーク | Java 21、Spring Boot 4.2（Web MVC、Data JPA、Validation、Thymeleaf） |
| DB | PostgreSQL 17、Flyway（テーブルとサンプルデータを SQL で管理）、Hibernate |
| PDF | Apache PDFBox 3.0、IPAex 明朝（フォントを PDF に埋め込み） |
| QR・バーコード | ZXing 3.5 |
| 画面 | HTML / CSS / JavaScript、Konva.js 10.9（キャンバス描画） |
| テスト | JUnit 5、Mockito |
| 実行環境 | Docker、Docker Compose |
| 公開 | Render（アプリ）、Neon（PostgreSQL） |

---

## 動かし方

### 1. ブラウザで見る（いちばん簡単）
上のデモ URL を開くだけです。

### 2. 自分の PC で Docker を使って動かす
[Docker Desktop](https://www.docker.com/products/docker-desktop/) が必要です。

```bash
git clone https://github.com/y-iri-se/report-layout-demo.git
cd report-layout-demo
docker compose up --build
```

起動したら http://localhost:8080/reports を開きます。止めるときは `docker compose down` です。
アプリと PostgreSQL がまとめて起動し、サンプルデータが入った状態から始まります。

### 3. 開発用（Eclipse などで動かす）
1. PostgreSQL に空のデータベースを作る（例：`sampledb`）
2. `src/main/resources/application-local.properties.example` をコピーして `application-local.properties` を作り、接続先とパスワードを書く（このファイルは Git に上げない設定にしてある）
3. `SampleProjectApplication` を起動する（テーブルは Flyway が自動で作る）

```bash
./mvnw test   # テスト（アプリの起動テストは 3. の DB が必要）
```

---

## 帳票レイアウトの仕組み

レイアウトは `report_layouts` テーブルに **1 部品 = 1 行** で入っています。座標の単位は mm、原点は用紙の左上です。

| 種別（item_type） | 意味 | 主に使う項目 |
|---|---|---|
| F | 用紙設定 | `margin`（上,下,左,右）, `format`（`landscape` なら A4 横、空なら A4 縦） |
| H1〜H3 / B1〜B3 | 文字（ヘッダー / ボディ） | `x`, `y`（文字の左上）, `outvalue`, `value_type`（f=固定値 / v=変数）, `font_size`, `justify`, `format`（bold） |
| L | 線 | `x`, `y`, `x2`, `y2`, `linewidth` |
| CS / CE | 繰り返しの開始 / 終了 | CS の `x`〜`x2`, `y`〜`y2` が 1 ブロック。`repeat_count`（上,下,左,右。元の 1 回を含めた回数） |
| QR / BC | QR コード / バーコード | `x`〜`x2`, `y`〜`y2` が描く範囲。BC は `format` に `code128` / `ean13` |

### 構成
```
画面（Thymeleaf + report.js + Konva）
   │  JSON（fetch）
   ▼
Controller ─ ReportLayoutApiController  … 検索・登録・採番の API
           ─ CodeApiController          … QR・バーコードのマス目を返す API
           ─ ReportPdfController        … PDF を返す
   ▼
Service    ─ ReportLayoutService        … 登録（全削除→全登録）と、行の並びのチェック
           ─ ReportPdfService           … PDFBox で PDF を描く
           ─ CodeMatrixService          … ZXing でマス目を作る（画面と PDF で共通）
   ▼
Repository（Spring Data JPA） → PostgreSQL（Flyway で管理）
```

| API | 内容 |
|---|---|
| `GET /api/reports` | 帳票 ID の一覧 |
| `GET /api/reports/{id}/layouts` | レイアウトの取得 |
| `PUT /api/reports/{id}/layouts` | レイアウトの登録（全行を置き換え） |
| `GET /api/reports/next-id` | 新規作成用の帳票 ID |
| `GET /api/codes/matrix` | QR・バーコードのマス目 |
| `GET /reports/{id}/pdf` | PDF |

---

## 設計で考えたこと

- **テーブルは 1 つ、`margin` と `repeat_count` はカンマ区切り**
  実務で使っていた形に合わせました。カラムを増やさずに済む代わりに、形式は DB の CHECK 制約（正規表現）と、画面・サーバーの入力チェックの 3 か所でそろえて守っています。
- **登録は「その帳票の行を全部消して、送られた内容で全部入れ直す」**
  行の追加・削除・並べ替えを差分で扱うより単純で、行番号も 1 から振り直せます。1 つのトランザクションで行い、チェックで誤りがあれば何も消えません（単体テストで確認）。代わりに、登録日時は毎回その時刻になります。
- **チェックは 2 段階**
  項目ごとの形式は Bean Validation（`@Valid`）、「CS と CE の対応」「用紙設定は 1 件だけ」のような行と行の関係は Service で確認します。
- **画面と PDF で同じ計算**
  余白・繰り返し・均等割りの計算方法を決めてから、JavaScript（画面）と Java（PDF）の両方に同じ手順で実装しました。QR・バーコードは、どちらも同じ API（ZXing）が作るマス目を描くので、ずれません。
- **QR・バーコードは画像にせず、四角の集まりとして描く**
  PDF を拡大しても線がぼやけず、印刷にも向いています。
- **公開用の工夫**
  - DB の接続情報は環境変数から読み、パスワードは Git に入れない
  - `demo` プロファイルでは起動のたびに DB を作り直し、サンプルの状態に戻す（誰が触っても次の人はきれいな状態）
  - メモリ 512MB の無料プランに合わせて、JVM・スレッド数・DB 接続数を調整
  - 1 つの帳票は 100 行まで（画面とサーバーの両方でチェック）
  - API を直接呼ばれても困らないように、帳票 ID は 3 桁の数字だけ、QR・バーコードに変換する値は 50 文字まで、数値項目は範囲をチェック
  - 公開 URL のトップ（`/`）を開いても、帳票の画面に移動する
  - フォントは再配布できる IPAex 明朝をプロジェクトに同梱（MS 明朝はサーバーにも入っておらず、配布もできないため）

---

## つまずいたことと解決

| 起きたこと | 原因と解決 |
|---|---|
| Eclipse で `Cannot access session scope outside of a scoping block` | Eclipse の Maven 連携（m2e）が新しい maven-jar-plugin に対応していなかった → プラグインのバージョンを 3.4.2 に固定 |
| 起動時に Flyway のチェックサムエラー | 適用済みの `V1__…sql` を書き換えたため。Flyway は毎回ファイルの内容を照合する → 適用済みのファイルは変えず、変更は `V2` として追加するルールにした |
| DB ツール（A5:SQL）でテーブルが見えない | 別のデータベース（`postgres`）に接続したままだった → 接続先を作り直して解決 |
| 複合主キー（`@IdClass`）でエラー | ID クラスのフィールド名・型がエンティティの `@Id` と一致していなかった |
| 削除してから登録すると主キー重複 | メソッド名だけの削除（`deleteBy…`）だと、Hibernate が INSERT を先に実行することがある → `@Modifying` 付きの JPQL の DELETE にして、その場で実行 |
| PDF で文字の位置がずれる | PDF は原点が左下、文字はベースライン基準 → y を反転し、フォントの ascent を引いて「左上基準」にそろえた |
| PDF で `setLineWidth` が例外 | 文字を書いている途中（beginText〜endText）は線の太さを変えられない → 太字の設定を beginText の前に移動 |
| アプリが起動しない（例外ハンドラー） | 同じ例外クラスの `@ExceptionHandler` を 2 つ書いていた → 片方を正しい例外クラスに修正 |
| Maven でビルドが成功するのに、実行時にエラー | Eclipse が先にクラスファイルを作っていて、Maven が「コンパイル不要」と判断していた → きれいな状態のコピーでビルドして確認する手順に |
| Docker Desktop がインストールできない | Windows の「仮想マシン プラットフォーム」が無効だった → 管理者で `wsl --install` → 再起動 |
| 公開先で DB につながらない | 接続 URL の `//` の後ろに `@` が 1 文字残っていた。ホスト名に届くことを確かめてから URL を修正 |

---

## 開発の進め方（AI の使い方）

AI（Claude）と相談しながら作りました。担当は次のとおりです。

| 部分 | 担当 |
|---|---|
| 仕様（帳票の項目、余白・繰り返し・均等割りの考え方など） | 自分（業務で扱っていた仕様をもとに決定） |
| 画面（HTML / CSS / JavaScript） | AI が作成し、説明を受けて内容を理解 |
| Java（Entity・Repository・Service・Controller・PDF・テストなど） | AI が「何を書くか」をコメントの骨組みで示し、**自分で実装**。AI のレビューを受けて修正 |
| DB・Docker・公開の設定 | AI と一緒に設定し、動作を確認 |

---

## 制限事項

- ログイン・権限管理はありません（デモのため）
- 変数（`value_type = v`）は `{name}` と表示するだけで、値の差し込みは行いません
- PDF は A4（縦・横）の 1 ページです
- QR コード・バーコードは周りの余白（クワイエットゾーン）を付けずに描くので、配置するときに周りを少し空けてください
- スマートフォンでの表示・操作は想定していません（PC 向け）

---

## ライセンス

このリポジトリのソースコードにはライセンスを付けていません（閲覧用のポートフォリオです）。
使用しているライブラリ・フォントは、それぞれ次のライセンスです。

| 名前 | ライセンス |
|---|---|
| Spring Boot / Spring Framework / Hibernate / Jackson / Flyway / Thymeleaf / Apache PDFBox / ZXing | Apache License 2.0 |
| PostgreSQL JDBC Driver | BSD-2-Clause |
| Konva.js（`static/js/lib/konva/`、LICENSE 同梱） | MIT |
| Lombok / Mockito | MIT |
| JUnit 5 | EPL 2.0 |
| IPAex 明朝（`resources/font/`、ライセンス文同梱） | IPA フォントライセンス v1.0 |
