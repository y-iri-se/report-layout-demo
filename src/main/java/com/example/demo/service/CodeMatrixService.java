package com.example.demo.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;

/**
 * QR コード・バーコードの「黒白のマス目」を作る（ZXing を使う）
 *  ・画面（API）と PDF の両方がこのクラスを使う → 作り方が 1か所にまとまり、見た目がずれない
 */
@Service
public class CodeMatrixService {

	/** 変換できる文字数の上限（report_layouts.outvalue の長さに合わせる） */
	private static final int MAX_LENGTH = 50;

	/**
	 * マス目を作る
	 *  @param itemType "QR" か "BC"
	 *  @param format   BC のときの種類 "code128" / "ean13"（QR では使わない。null でもよい）
	 *  @param value    変換する文字（出力値）
	 *  @return 黒いマスが true の BitMatrix（getWidth() / getHeight() / get(x, y) で読める）
	 *  @throws IllegalArgumentException 変換できないとき（メッセージは利用者にそのまま見せられる文）
	 *
	 *  ・幅 0 で作ると、いちばん小さいマス目になる（拡大は画面・PDF 側でする）
	 *  ・バーコードは縦が同じ模様なので、高さ 1（1行）で作る
	 *  ・周りの余白（MARGIN）は 0。読み取りやすくするには、配置するときに周りを少し空ける
	 */
	public BitMatrix encode(String itemType, String format, String value) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("出力値を入力してください。");
		}
		// 長さの上限（DB の outvalue と同じ 50文字）。API を直接呼ばれて、極端に長い値で重い処理をさせられないように
		if (value.length() > MAX_LENGTH) {
			throw new IllegalArgumentException("出力値は " + MAX_LENGTH + " 文字以内で入力してください。");
		}
		BarcodeFormat barcodeFormat = switch (itemType) {
		case "QR" -> BarcodeFormat.QR_CODE;

		case "BC" -> {
			if ("ean13".equals(format)) {
				yield BarcodeFormat.EAN_13;
			}
			yield BarcodeFormat.CODE_128;
		}

		default -> throw new IllegalArgumentException(
				"未対応の種類です: " + itemType);
		};

		boolean isQr = barcodeFormat == BarcodeFormat.QR_CODE;
		// エラー文に出す名前（QR なのに「バーコード」と出ないように）
		String codeName = isQr ? "QR コード" : "バーコード";

		// 設定：周りの余白は 0。QR だけ日本語を入れられるように UTF-8
		Map<EncodeHintType, Object> hints = new HashMap<>();
		hints.put(EncodeHintType.MARGIN, 0);
		if (isQr) {
			hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
		}
		try {
			// 幅 0 ＝ いちばん小さいマス目。高さは QR なら 0、バーコードなら 1行
			return new MultiFormatWriter().encode(value, barcodeFormat, 0, isQr ? 0 : 1, hints);
		} catch (WriterException e) {
			// チェック例外（QR に入りきらない など）
			throw new IllegalArgumentException(codeName + "に変換できません：" + value, e);
		} catch (IllegalArgumentException e) {
			// ZXing がそのまま投げる（JAN の桁数が違う、CODE128 に日本語 など）
			if (barcodeFormat == BarcodeFormat.EAN_13) {
				throw new IllegalArgumentException("JAN は数字 12～13 桁で入力してください。", e);
			}
			throw new IllegalArgumentException(codeName + "に変換できません：" + value, e);
		}
	}
}
