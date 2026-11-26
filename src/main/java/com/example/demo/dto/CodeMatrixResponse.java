package com.example.demo.dto;

import java.util.ArrayList;
import java.util.List;

import com.google.zxing.common.BitMatrix;

/**
 * 画面に返すマス目   { "width": 21, "height": 21, "rows": ["1011…", …] }
 *  ・rows は 1行ずつの文字列。黒いマスが "1"、白いマスが "0"
 *    （true/false の 2次元配列より JSON が短くなり、画面でも 1文字ずつ見るだけで描ける）
 */
public record CodeMatrixResponse(int width, int height, List<String> rows) {

	/** BitMatrix から作る（ReportLayoutResponse.from と同じ考え方） */
	public static CodeMatrixResponse from(BitMatrix matrix) {
		List<String> matrixList = new ArrayList<String>();
		// 外側が y（行）、内側が x（列）。「< 高さ」「< 幅」で 0 〜 高さ-1、0 〜 幅-1 を全部回る
		for (int y = 0; y < matrix.getHeight(); y++) {
			// 1行ごとに新しく作る（外で 1回だけ作ると、前の行の文字が残って行が伸びていく）
			StringBuilder sb = new StringBuilder();
			for (int x = 0; x < matrix.getWidth(); x++) {
				sb.append(matrix.get(x, y) ? '1' : '0'); // get は（列, 行）の順
			}
			matrixList.add(sb.toString());
		}

		return new CodeMatrixResponse(matrix.getWidth(), matrix.getHeight(), matrixList);
	}
}
