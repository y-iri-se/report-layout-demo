package com.example.demo.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.ReportLayout;
import com.google.zxing.common.BitMatrix;

import lombok.RequiredArgsConstructor;

//役割：帳票ID を受け取り、レイアウトどおりに描いた PDF をバイト配列で返す
//  段階5の仕様（画面の report.js と同じ計算）
//  ・余白     F の margin「上,下,左,右」。部品はすべて（左, 上）だけずらして印字する
//  ・繰り返し CS〜CE の中身を、CS の枠の大きさ（x2-x / y2-y）ずつずらして描く
//             repeat_count「上,下,左,右」は元の1回を含めた回数
//  ・均等割り justify =「文字サイズ何文字分の幅」。その幅に文字を均等に並べる

@Service
@Transactional(readOnly = true) // このクラスのメソッドは基本「読み取り専用」
@RequiredArgsConstructor

public class ReportPdfService {

	private static final float MM_TO_PT = (float) (72 / 25.4);

	/** 用紙設定（F）の format がこの値なら A4 横（空なら A4 縦） */
	private static final String LANDSCAPE = "landscape";

	private final ReportLayoutService reportLayoutService;
	private final CodeMatrixService codeMatrixService;

	/**
	 * 埋め込むフォント（IPAex 明朝。application.properties の report.pdf.font）
	 *  ・File ではなく Resource で受け取る。jar（Docker で動かす形）の中のファイルは File として開けないが、
	 *    Resource なら jar の中でも getInputStream() で読める
	 *  ・.ttf は 1ファイル 1フォントなので、フォント名の指定はいらない
	 */
	@Value("${report.pdf.font}")
	private Resource font;

	private float mmToPt(BigDecimal mm) {
		return mm == null ? 0 : (mm.floatValue() * MM_TO_PT);
	}

	/** float（mm）用。ずらす量 dx, dy は計算で作る float なのでこちらを使う（オーバーロード） */
	private float mmToPt(float mm) {
		return mm * MM_TO_PT;
	}

	public byte[] createPdf(String reportId) throws IOException {
		List<ReportLayout> reportList = reportLayoutService.getLayouts(reportId);

		try (PDDocument pdc = new PDDocument();
				ByteArrayOutputStream bao = new ByteArrayOutputStream();) {
			// 用紙設定（F）の行。用紙の向きと余白に使う（F の行がなければ A4 縦・余白なし）
			ReportLayout layout = reportList.stream()
					.filter(l -> "F".equals(l.getItemType()))
					.findFirst()
					.orElse(null);

			// ① 用紙を作る。F の format が "landscape" なら A4 横（縦の A4 の幅と高さを入れ替える）
			//    PDRectangle.A4 は縦向き：getWidth() が短い辺、getHeight() が長い辺
			boolean landscape = layout != null && LANDSCAPE.equals(layout.getFormat());
			PDRectangle size = landscape
					? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
					: PDRectangle.A4;
			PDPage page = new PDPage(size);
			pdc.addPage(page); // ② PDF に綴じる
			// ③ 高さを取り出す。向きに合わせた高さになるので、y の反転の計算はそのままで横向きにも使える
			float pageHeight = page.getMediaBox().getHeight();

			// フォントを読み込む（読み口の InputStream は、読み終わったら try-with-resources で閉じる）
			PDFont pdfFont;
			try (InputStream fontStream = font.getInputStream()) {
				pdfFont = PDType0Font.load(pdc, fontStream, true);
			}

			// ④ 余白の補正量（mm）。F の行がない・margin が未設定なら 0（ずらさない）
			float[] margins = parseNumbers(layout == null ? null : layout.getMargin(), 4);
			float leftM = margins[2]; // 「上,下,左,右」の 3番目
			float topM = margins[0]; // 「上,下,左,右」の 1番目

			try (PDPageContentStream pcs = new PDPageContentStream(pdc, page)) {
				// 繰り返しブロックを読み飛ばすため、i を自分で動かせる「普通の for 文」にしている
				for (int i = 0; reportList.size() > i; i++) {
					ReportLayout report = reportList.get(i);
					switch (report.getItemType()) {
					// F は ④ で使い済み。CE は CS の処理でまとめて読み飛ばす
					case "F", "CE" -> {
					}

					case "L" -> {
						drawLine(pcs, report, pageHeight, leftM, topM);
					}

					case "H1", "H2", "H3", "B1", "B2", "B3" -> {
						drawText(pcs, report, pdfFont, pageHeight, leftM, topM);
					}

					case "QR", "BC" -> {
						drawCode(pcs, report, pageHeight, leftM, topM);
					}

					case "CS" -> {
						// i の次の行から、最初の CE を探す（リストの番号は 0 始まり。行番号 lineNo とは別物）
						int ceIndex = i + 1;
						while (ceIndex < reportList.size() && !"CE".equals(reportList.get(ceIndex).getItemType())) {
							ceIndex++;
						}
						// CS と CE の間の行だけ（subList の終わりの番号の行は含まれない）
						List<ReportLayout> repeatItem = reportList.subList(i + 1, ceIndex);
						drawRepeat(pcs, report, repeatItem, pdfFont, pageHeight, leftM, topM);
						// 中身は drawRepeat で描いたので、CE まで飛ばす（次の周で i++ され CE の次の行へ）
						i = ceIndex;
					}

					}
				}
			}

			pdc.save(bao);

			return bao.toByteArray();
		}
	}

	/**
	 * L：線を描く
	 * @param dx, dy ずらす量（mm）。余白の補正＋繰り返しの分
	 */
	private void drawLine(PDPageContentStream cs, ReportLayout item, float pageHeight, float dx, float dy) throws IOException {
		// ① 線の太さ（mm → pt。未指定なら 0.5pt）
		cs.setLineWidth(item.getLinewidth() == null ? 0.5f : mmToPt(item.getLinewidth()));

		// ② 座標を pt に直す。PDF は原点が左下なので y は「用紙の高さ − 上からの距離」
		//    下にずらす（dy）は、上からの距離が増える＝ PDF の y は減るので引く
		float x = mmToPt(item.getX()) + mmToPt(dx);
		float y = pageHeight - mmToPt(item.getY()) - mmToPt(dy);
		float x2 = mmToPt(item.getX2()) + mmToPt(dx);
		float y2 = pageHeight - mmToPt(item.getY2()) - mmToPt(dy);

		// ③ 始点へ移動 → ④ 終点までの道筋 → ⑤ 実際に描く
		cs.moveTo(x, y);
		cs.lineTo(x2, y2);
		cs.stroke();
	}

	/**
	 * H / B：文字を描く（均等割りあり）
	 * @param dx, dy ずらす量（mm）。余白の補正＋繰り返しの分
	 */
	private void drawText(PDPageContentStream cs, ReportLayout item, PDFont font, float pageHeight, float dx, float dy) throws IOException {
		// 表示する文字：変数（v）は {name} のように括弧付き（値の差し込みは今回は行わない）
		String value = item.getOutValue() == null ? "" : item.getOutValue();
		String text = "v".equals(item.getValueType()) ? "{" + value + "}" : value;
		if (text.isEmpty()) {
			return; // 描く文字がない
		}

		float fontsize = item.getFontSize() == null ? 10.5f : item.getFontSize().floatValue();

		// 均等割り（単位はすべて pt）。どちらも 0 なら「何もしない」のと同じ
		float spacing = 0.0f; // 文字と文字の間隔（2文字以上のとき）
		float shiftX = 0.0f; // 中央に寄せる量（1文字のとき。1文字だと間隔が効かないため x をずらす）
		if (item.getJustify() != null
				&& item.getJustify().compareTo(BigDecimal.ZERO) > 0) {
			float targetWidth = fontsize * item.getJustify().floatValue(); // 目標の幅
			float fontWidth = font.getStringWidth(text) / 1000 * fontsize; // 今の文字の幅
			float remainder = targetWidth - fontWidth; // あまり（0 以下なら縮めない）
			int fontLen = text.codePointCount(0, text.length()); // 文字数
			if (fontLen == 1 && remainder > 0) {
				shiftX = remainder / 2;
			} else if (fontLen >= 2 && remainder > 0) {
				spacing = remainder / (fontLen - 1);
			}
		}

		float ascent = font.getFontDescriptor().getAscent() / 1000 * fontsize;
		float baseline = pageHeight - mmToPt(item.getY()) - ascent;

		// 書式（format）ごとの設定。beginText より前に行う（文字を書いている間は線の太さを変えられない）
		//  ・format は未設定（null）の文字が多い。String の switch は null だと NullPointerException になるので
		//    case null で受け止める（Java 21 から書ける）
		//  ・書式を増やすときは case を足し、必要なら下の「元に戻す」にも戻し方を足す
		switch (item.getFormat()) {
		case "bold" -> {
			cs.setRenderingMode(RenderingMode.FILL_STROKE);
			cs.setLineWidth(0.3f);
		}
		case null, default -> {
			// 書式なし：何もしない
		}
		}

		cs.setCharacterSpacing(spacing);
		cs.beginText();
		cs.setFont(font, fontsize);
		cs.newLineAtOffset(mmToPt(item.getX()) + mmToPt(dx) + shiftX, baseline - mmToPt(dy));
		cs.showText(text);
		cs.endText();
		// 次の文字に残らないように元に戻す（書式に関係なく毎回戻しておけば、case を増やしても戻し忘れない）
		cs.setCharacterSpacing(0);
		cs.setRenderingMode(RenderingMode.FILL);
	}

	/**
	 * 繰り返しブロック：CS〜CE の中身を、間隔ずつずらして何回も描く（CS の四角そのものは印字しない）
	 *  ・行は -(上 - 1) 〜 (下 - 1)、列は -(左 - 1) 〜 (右 - 1)（回数は元の1回を含める）
	 *    例：'0,10,0,0' → 行 0〜9、列 0 だけ
	 * @param offsetX, offsetY 余白のずらす量（mm）
	 */
	private void drawRepeat(PDPageContentStream cs, ReportLayout block, List<ReportLayout> items,
			PDFont font, float pageHeight, float offsetX, float offsetY) throws IOException {
		// ① 間隔（mm）：CS の枠の大きさ
		float intervalWidth = block.getX2().subtract(block.getX()).floatValue();
		float intervalHeight = block.getY2().subtract(block.getY()).floatValue();

		// ② 回数「上,下,左,右」（float で受け取って int に戻す）
		float[] repeatCount = parseNumbers(block.getRepeatCount(), 4);
		int up = (int) repeatCount[0];
		int down = (int) repeatCount[1];
		int left = (int) repeatCount[2];
		int right = (int) repeatCount[3];

		// ③ 何行目〜何行目、何列目〜何列目を描くか（回数 0 のときも 0 行目＝元の位置は描く）
		int rowStart = -Math.max(up - 1, 0);
		int rowEnd = Math.max(down - 1, 0);
		int colStart = -Math.max(left - 1, 0);
		int colEnd = Math.max(right - 1, 0);

		// ④ 行と列の二重ループ（End も描くので「<=」）
		for (int row = rowStart; row <= rowEnd; row++) {
			for (int col = colStart; col <= colEnd; col++) {
				// その回のずらす量（mm）＝ 余白のずらす量 ＋ 何列目（何行目）× 間隔
				float dx = offsetX + col * intervalWidth;
				float dy = offsetY + row * intervalHeight;

				// ブロックの中身を 1件ずつ描く（線か文字かで呼ぶメソッドを分ける）
				for (ReportLayout item : items) {
					if ("L".equals(item.getItemType())) {
						drawLine(cs, item, pageHeight, dx, dy);
					} else if ("QR".equals(item.getItemType()) || "BC".equals(item.getItemType())) {
						drawCode(cs, item, pageHeight,dx, dy);
					} else {
						drawText(cs, item, font, pageHeight, dx, dy);
					}
				}
			}
		}
	}

	/**
	 * QR / BC：黒いマスを四角で描く（画像にしないので、拡大しても線がぼやけない）
	 *  ・変数（v）や出力値が空のときは、値がないので描かない
	 *  ・1マスの大きさ = 範囲 ÷ マスの数。QR は正方形を保つ（横と縦の小さい方にそろえる）
	 *  ・addRect は「左下の角」を指定する。PDF は下から数えるので、行の「下の辺」＝ (行 + 1) を使う
	 *  ・四角は addRect で全部足してから、最後に fill() を 1回だけ呼んでまとめて塗る
	 * @param dx, dy ずらす量（mm）。余白の補正＋繰り返しの分
	 */
	private void drawCode(PDPageContentStream cs, ReportLayout item, float pageHeight, float dx, float dy)
			throws IOException {
		if ("v".equals(item.getValueType()) || item.getOutValue() == null || item.getOutValue().isBlank()) {
			return; // 値がないので描けない（null を先に確かめないと isBlank で NullPointerException）
		}
		BitMatrix cells = codeMatrixService.encode(item.getItemType(), item.getFormat(), item.getOutValue());

		// 範囲の大きさ（pt）
		float width = mmToPt(item.getX2().floatValue() - item.getX().floatValue());
		float height = mmToPt(item.getY2().floatValue() - item.getY().floatValue());

		// 1マスの大きさ（pt）。QR は正方形を保つ
		float horizontal = width / cells.getWidth();
		float vertical = height / cells.getHeight();
		if ("QR".equals(item.getItemType())) {
			horizontal = vertical = Math.min(horizontal, vertical);
		}

		// 範囲の左上（pt。上から測った距離）
		float left = mmToPt(item.getX().floatValue()) + mmToPt(dx);
		float top = mmToPt(item.getY().floatValue()) + mmToPt(dy);

		for (int row = 0; row < cells.getHeight(); row++) {
			for (int col = 0; col < cells.getWidth(); col++) {
				if (!cells.get(col, row)) {
					continue; // 白いマスは描かない
				}
				// 位置も大きさも「1マスの大きさ」（horizontal / vertical）で計算する
				float x = left + col * horizontal;
				float y = pageHeight - (top + (row + 1) * vertical);
				cs.addRect(x, y, horizontal, vertical);
			}
		}
		cs.fill();
	}

	/**
	 * 「1,2,3,4」形式の文字列を数値の配列にする
	 *  ・null や空なら、長さ count の 0 の配列（＝ずらさない・繰り返さない）
	 *  ・margin（小数あり）と repeatCount（整数）の両方で使うので float にしている
	 */
	private float[] parseNumbers(String csv, int count) {
		float[] numbers = new float[count]; // 中身は最初から全部 0
		if (csv == null || csv.isBlank()) {
			return numbers;
		}
		String[] parts = csv.split(",");
		for (int i = 0; i < count && i < parts.length; i++) {
			numbers[i] = Float.parseFloat(parts[i].trim());
		}
		return numbers;
	}
}
