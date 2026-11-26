package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.demo.dto.ReportLayoutRequest;
import com.example.demo.entity.ReportLayout;
import com.example.demo.exception.LayoutValidationException;
import com.example.demo.repository.ReportLayoutRepository;

/**
 * ReportLayoutService の単体テスト（DB を使わない）
 *
 *  考え方
 *  ・Repository は「偽物（モック）」にする。DB がなくても動き、何を返すかをテストごとに決められる
 *  ・@SpringBootTest（アプリ全体を起動）ではなく Mockito だけで動かすので、速い
 *  ・テスト 1つは「準備 → 実行 → 確認」の 3段で書く（Given / When / Then）
 *
 *  使うもの（import は書きながら Ctrl+Shift+O で追加）
 *  ・when(モック.メソッド(…)).thenReturn(値)        … 準備：モックが返す値を決める
 *  ・assertEquals(期待値, 実際の値)                  … 確認：値が同じか（JUnit の Assertions）
 *  ・assertThrows(例外クラス.class, () -> 実行)       … 確認：例外が投げられるか。投げられた例外が戻り値で取れる
 *  ・verify(モック).メソッド(…)                      … 確認：そのメソッドが呼ばれたか
 *  ・verify(モック, never()).メソッド(any())         … 確認：一度も呼ばれていないか
 *  ・ArgumentCaptor                                  … 確認：モックに渡された引数を取り出して中身を見る
 */
@ExtendWith(MockitoExtension.class)
class ReportLayoutServiceTest {

	@Mock
	ReportLayoutRepository repository; // 偽物の Repository

	@Mock
	CodeMatrixService codeMatrixService; // 偽物の QR・バーコード作成（Service のコンストラクタに必要）

	@InjectMocks
	ReportLayoutService service; // 上の偽物を使って、本物の Service を作る

	// ===== 採番 =====

	/** 帳票が 1件もないとき "001"（テーブルが空だと SQL の MAX は null を返す） */
	@Test
	void 採番_帳票がないとき001() {
		// 準備：偽物の Repository に「null を返して」と教える（＝ DB が空の状態をまねる）
		//       ※ 何も教えなくても null だが、テストの前提を読む人に分かるように書いておく
		when(repository.findMaxReportId()).thenReturn(null);

		// 実行：本物の Service を呼ぶ（中で上の偽物が呼ばれる）
		String testNextId = service.getNextReportId();

		// 確認：期待値 → 実際の値 の順
		assertEquals("001", testNextId);
	}

	/** 最大が "002" のとき "003"（+1 されて、3桁にゼロ埋めされているか） */
	@Test
	void 採番_最大の次の番号になる() {
		// 準備：001・002 が登録済みの状態をまねる
		when(repository.findMaxReportId()).thenReturn("002");

		// 実行
		String testNextId = service.getNextReportId();

		// 確認
		assertEquals("003", testNextId);
	}

	/** 最大が "999" のとき IllegalStateException（999 + 1 = 1000 は VARCHAR(3) に入らない） */
	@Test
	void 採番_999の次は例外() {
		// 準備：999 まで使い切った状態をまねる（+1 は Service がするので、ここは "999" のまま）
		when(repository.findMaxReportId()).thenReturn("999");

		// 実行と確認：例外が投げられるか。if で分岐させず、assert が必ず実行される形にする
		IllegalStateException ex = assertThrows(
				IllegalStateException.class,
				() -> service.getNextReportId());

		// 確認：メッセージも Service と同じか（画面のお知らせに出る文）
		assertEquals("帳票を登録できる最大件数を超えています。", ex.getMessage());
	}

	// ===== 登録 =====

	@Test
	void 登録_行番号が1から振られる() {
	    // Arrange
	    List<ReportLayoutRequest> requests = List.of(
	            paper(),
	            repeatStart(),
	            text("テスト"),
	            repeatEnd());

	    // Act
	    service.save("001", requests);

	    // Assert
	    verify(repository).deleteAllByReportId("001");

	    ArgumentCaptor<List<ReportLayout>> captor = ArgumentCaptor.captor();
	    verify(repository).saveAll(captor.capture());

	    List<ReportLayout> savedList = captor.getValue();

	    assertEquals(4, savedList.size());

	    assertEquals(1, savedList.get(0).getLineNo());
	    assertEquals(4, savedList.get(3).getLineNo());

	    assertEquals("001", savedList.get(0).getReportId());
	    assertEquals("001", savedList.get(3).getReportId());
	}

	@Test
	void 登録_CEがないとエラーで何も消えない() {
	    // Arrange
	    List<ReportLayoutRequest> requests = List.of(
	            paper(),
	            repeatStart(),
	            text("テスト"));

	    // Act
	    LayoutValidationException ex = assertThrows(
	            LayoutValidationException.class,
	            () -> service.save("001", requests));

	    // Assert
	    assertTrue(
	            ex.getErrorList().contains("CS に対応する CE がありません"));

	    verify(repository, never()).deleteAllByReportId(anyString());
	    verify(repository, never()).saveAll(anyList());
	}

	@Test
	void 登録_出力値が空だと行番号付きのエラー() {
	    // Arrange
	    List<ReportLayoutRequest> requests = List.of(
	            paper(),
	            text(" "));

	    // Act
	    LayoutValidationException ex = assertThrows(
	            LayoutValidationException.class,
	            () -> service.save("001", requests));

	    // Assert
	    assertTrue(
	            ex.getErrorList().get(0).startsWith("2行目："));
	}

	/** 帳票ID が 3桁の数字でないと IllegalArgumentException になり、削除も登録もされない */
	@Test
	void 登録_帳票IDが3桁の数字でないとエラー() {
		List<ReportLayoutRequest> requests = List.of(paper());

		IllegalArgumentException ex = assertThrows(
				IllegalArgumentException.class,
				() -> service.save("abcd", requests));

		assertEquals("帳票ID は 3桁の数字（001〜999）で指定してください。", ex.getMessage());
		verify(repository, never()).deleteAllByReportId(anyString());
		verify(repository, never()).saveAll(anyList());
	}

	// ===== テスト用の部品を作る補助メソッド =====
	//  ReportLayoutRequest は項目が 14個あり、毎回 new すると読みにくいので、種類ごとに作る

	//  record の new は、宣言の順番どおりに 14個すべて渡す
	//  （itemType, valueType, outValue, x, x2, y, y2, justify, fontName, fontSize, format, linewidth, margin, repeatCount）

	/** F（用紙設定）。margin だけ "10,10,10,10"、ほかは null */
	private ReportLayoutRequest paper() {
	    return new ReportLayoutRequest(
	            "F",
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            "10,10,10,10",
	            null);
	}

	/**
	 * CS（繰り返し開始）。x=8, y=26, x2=200, y2=33, repeatCount "0,10,0,0"
	 *  ・BigDecimal は new BigDecimal("8") のように文字列から作る（小数の誤差が出ない）
	 */
	private ReportLayoutRequest repeatStart() {
	    return new ReportLayoutRequest(
	            "CS",
	            null,
	            null,
	            new BigDecimal("8"),
	            new BigDecimal("200"),
	            new BigDecimal("26"),
	            new BigDecimal("33"),
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            "0,10,0,0");
	}


	/** CE（繰り返し終了）。itemType だけ "CE"、ほかは null */
	private ReportLayoutRequest repeatEnd() {
	    return new ReportLayoutRequest(
	            "CE",
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null);
	}

	/** 文字（B1・固定値）。x=10, y=30、出力値は引数 */
	private ReportLayoutRequest text(String outValue) {
	    return new ReportLayoutRequest(
	            "B1",
	            "f", // 固定値（valueType は v か f）
	            outValue,
	            new BigDecimal("10"),
	            null,
	            new BigDecimal("30"),
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null,
	            null);
	}
}
