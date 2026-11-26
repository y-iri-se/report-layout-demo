# =====================================================================
# アプリのイメージを作る（2段階ビルド）
#   1段目 build   … JDK（コンパイラ入り）で jar を作る
#   2段目 実行用  … JRE（実行だけ）に jar だけを持ってくる → イメージが小さく、ソースも含まれない
# 使い方は compose.yaml から（docker compose up --build）
# =====================================================================

# ---------- 1段目：jar を作る ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# 先に Maven の設定だけコピーして依存ライブラリを取ってくる
# （ソースだけ変えたときは、この重い手順をキャッシュから再利用できる）
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline

# ソースをコピーして jar を作る（テストは DB が必要なので、ここでは飛ばす）
COPY src src
RUN ./mvnw -q -B package -DskipTests

# ---------- 2段目：実行用 ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/SampleProject-0.0.1-SNAPSHOT.jar app.jar

# メモリの使い方（無料のホスティングはメモリ 512MB なので、はみ出して強制終了されないように）
#   ・MaxRAMPercentage=70 … Java の主なメモリ（ヒープ）を、コンテナのメモリの 70% までにする
#                          （残りはクラスの情報やスレッドなど、ヒープ以外の分）
#   ・UseSerialGC        … メモリの片付け（GC）を、いちばん小さく動く方式にする
#   ・Xss512k            … スレッド 1本あたりのメモリを小さくする
#   JAVA_TOOL_OPTIONS は、Java が起動するときに自動で読み込む環境変数
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k"

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
