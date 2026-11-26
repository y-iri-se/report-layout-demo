package com.example.demo.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.ReportLayoutRequest;
import com.example.demo.entity.ReportLayout;
import com.example.demo.exception.LayoutValidationException;
import com.example.demo.repository.ReportLayoutRepository;

import lombok.RequiredArgsConstructor;

/*
クラスに readOnly = true を付けると、全メソッドが読み取り専用になる。
読み取り専用だと Hibernate が変更チェックを省くので、処理が少し軽くなる。
登録処理（全削除 → 全登録）を作るときは、そのメソッドにだけ
@Transactional を付けて書き込みを許可する。
途中で失敗したら全部取り消される。
*/

@Service // Spring に Service として登録する
@RequiredArgsConstructor // final フィールドを受け取るコンストラクタを Lombok が作る
@Transactional(readOnly = true) // このクラスのメソッドは基本「読み取り専用」
public class ReportLayoutService {
	private final ReportLayoutRepository reportLayoutRepository;
	private final CodeMatrixService codeMatrixService;

	/**
	 * プルダウン用：登録されている帳票IDの一覧
	 */
	public List<String> getReportIds() {
		return reportLayoutRepository.findReportIds();
	}

	/**
	 * 検索：指定した帳票のレイアウトを行番号順に取得
	 */
	public List<ReportLayout> getLayouts(String reportId) {
		return reportLayoutRepository.findByReportIdOrderByLineNoAsc(reportId);
	}

	/**
	 * 登録（帳票の行を全部消して、送られた内容で全部登録し直す）
	 *  ・クラスに readOnly = true が付いているので、このメソッドにだけ
	 *    @Transactional（readOnly なし）を付けて書き込みを許可する
	 *  ① validateStructure(requests) を呼ぶ（エラーならここで例外が投げられて終わる）
	 *  ② Repository の deleteAllByReportId で全削除
	 *  ③ 空の List<ReportLayout> を用意し、requests を普通の for 文で 1件ずつ回す
	 *       ・行番号は i + 1（1 から始める）
	 *       ・toEntity(reportId, 行番号) で変換して List に add
	 *  ④ Repository の saveAll で全部登録
	 */
	@Transactional
	public void save(String reportId, List<ReportLayoutRequest> requests) {
		validateStructure(requests);
		reportLayoutRepository.deleteAllByReportId(reportId);
		List<ReportLayout> layoutList = new ArrayList<>();
		for (int i = 0; requests.size() > i; i++) {
			ReportLayoutRequest request = requests.get(i);
			ReportLayout entity = request.toEntity(reportId, i + 1);
			layoutList.add(entity);
		}
		reportLayoutRepository.saveAll(layoutList);
	}

	/**
	 * 並び順・必須項目のチェック（@Valid ではチェックできない、行と行の関係を見る）
	 *  ① エラー文を溜める List<String> と、「今、繰り返しの中か」を表す boolean を用意
	 *  ② 普通の for 文で 1件ずつ見る（行番号 = i + 1 をエラー文の先頭に付ける。例："3行目：…"）
	 *       ・item_type ごとに switch
	 *           F        … 件数を数えておく
	 *           CS       … すでに中なら「繰り返しの入れ子はできません」、そうでなければ中に入る
	 *                       x, y, x2, y2 が null でないか / x2 > x, y2 > y か（BigDecimal は compareTo）
	 *           CE       … 中でなければ「対応する CS がありません」、そうなら外に出る
	 *           L        … x, y, x2, y2 が null でないか
	 *           それ以外（H・B）… x, y が null でないか / outValue が空でないか
	 *  ③ ループのあとで
	 *       ・F の件数が 1 でなければ「用紙設定（F）は 1件だけ必要です」
	 *       ・まだ中のままなら「CS に対応する CE がありません」
	 *  ④ エラー一覧が 1件以上なら LayoutValidationException を投げる
	 */
	private void validateStructure(List<ReportLayoutRequest> requests) {
		List<String> errorsList = new ArrayList<String>();
		boolean repeatFlg = false;
		int formatCount = 0;
		for (int i = 0; requests.size() > i; i++) {
			// i 番目の1行を変数に入れておく（requests.get(i) を何度も書かないため）
			ReportLayoutRequest r = requests.get(i);
			switch (r.itemType()) {
			case "F" -> {
				formatCount++;
			}
			case "CS" -> {
				if (!repeatFlg) {
					repeatFlg = true;
					if (r.x() == null || r.x2() == null || r.y() == null || r.y2() == null) {
						errorsList.add(i + 1 + "行目：" + "座標が未設定です。");
					} else {
						if (r.x2().compareTo(r.x()) <= 0) {
							errorsList.add(i + 1 + "行目：" + "x2はxより大きい値を指定してください。");
						}
						if (r.y2().compareTo(r.y()) <= 0) {
							errorsList.add(i + 1 + "行目：" + "y2はyより大きい値を指定してください。");
						}
					}
				} else {
					errorsList.add(i + 1 + "行目：" + "繰り返しの入れ子はできません");
				}

			}
			case "CE" -> {
				if (!repeatFlg) {
					errorsList.add(i + 1 + "行目：" + "対応する CS がありません");
				} else {
					repeatFlg = false;
				}
			}
			case "L" -> {
				if (r.x() == null || r.x2() == null || r.y() == null || r.y2() == null) {
					errorsList.add(i + 1 + "行目：" + "座標が未設定です。");
				}
			}

			case "H1", "H2", "H3", "B1", "B2", "B3" -> {
				if (r.x() == null || r.y() == null || r.outValue() == null || r.outValue().isBlank()) {
					errorsList.add(i + 1 + "行目：" + "座標または出力する文字が未設定です。");
				}
			}

			case "QR", "BC" -> {
				if (r.x() == null || r.x2() == null || r.y() == null || r.y2() == null) {
					errorsList.add(i + 1 + "行目：" + "座標が未設定です。");
				} else {
					if (r.x2().compareTo(r.x()) <= 0) {
						errorsList.add(i + 1 + "行目：" + "x2はxより大きい値を指定してください。");
					}
					if (r.y2().compareTo(r.y()) <= 0) {
						errorsList.add(i + 1 + "行目：" + "y2はyより大きい値を指定してください。");
					}
				}
				if (r.outValue() == null || r.outValue().isBlank()) {
					errorsList.add(i + 1 + "行目：" + "出力する内容が未設定です。");
				} else if ("f".equals(r.valueType())) {
					// 固定値のときだけ、本当に変換できるか確かめる（変数は値がまだないので確かめない）
					// ※ else if にして、出力値が空のときに同じ内容のエラーが 2件出ないようにしている
					try {
						codeMatrixService.encode(r.itemType(), r.format(), r.outValue());
					} catch (IllegalArgumentException e) {
						errorsList.add(i + 1 + "行目：" + e.getMessage());
					}
				}
			}

			}
		}

		if (formatCount != 1) {
			errorsList.add("用紙設定（F）は 1件だけ必要です");
		}
		if (repeatFlg) {
			errorsList.add("CS に対応する CE がありません");
		}
		if (errorsList.size() >= 1) {
			throw new LayoutValidationException(errorsList);
		}

	}

	/**
	 * 採番（新規作成ボタン用）
	 *  ① Repository の findMaxReportId を呼ぶ
	 *  ② null なら "001" を返す
	 *  ③ null でなければ Integer.parseInt で数値にして +1
	 *  ④ 999 を超えたら例外（帳票ID は VARCHAR(3) なので入らない）
	 *  ⑤ String.format("%03d", 数値) で 3桁ゼロ埋めにして返す
	 */
	public String getNextReportId() {
		String maxId = reportLayoutRepository.findMaxReportId();
		int nextId = 0;

		if (maxId == null) {
			nextId = 1;
		} else {
			nextId = Integer.parseInt(maxId) + 1;
			if (nextId > 999) {
				// 引数の誤りではなく「データの状態」で続けられないので IllegalStateException
				throw new IllegalStateException("帳票を登録できる最大件数を超えています。");
			}
		}
		maxId = String.format("%03d", nextId);
		return maxId;
	}
}