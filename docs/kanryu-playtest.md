# 環流変電街区の5対5試作

[Issue #7の設計・俯瞰図](https://github.com/Mike3EX/district-fps/issues/7#issuecomment-7243888896)のP0を、試合用ディメンション `districtfps:prototype_arena` に配置する。初回は既存ブロックのグレーボックス。床のYは64、プレイヤーの足元は65。中央の黄色い占領範囲は X `[-12,12)`、Z `[-9,9)`、足元 Y `[65,69)`。外周内側は88 × 128ブロック。

## 起動

1. Java 17で `./gradlew --no-daemon build`（Windowsは `gradlew.bat`）を実行する。READMEの「ローカル起動」に沿って専用サーバーと同じ版のクライアントを起動する。
2. 2人で試すときは、サーバーコンソールで `districtmatch start PlayerOne PlayerTwo`（実際の名前に置換）を実行する。5対5では各参加者を `tag PlayerName add map_amber` または `tag PlayerName add map_cobalt` でチーム分けし、`districtmatch start @a[tag=map_amber] @a[tag=map_cobalt]` を実行する。ゲーム内で実行する場合は先頭に `/` を付ける。
3. AmberはZ=-50、CobaltはZ=50から開始する。各5人のXは -8、-4、0、4、8。中央の黄色い床に進み、`districtmatch status` で占領を確認する。試合中にコンソールの `kill PlayerName` で撃破すると、20 TPSで8秒後に同じ枠へ戻る。待機中の再接続でも同じ復帰予定ティックを確認する。

既存の試合コマンドは各陣営25人まで受け付ける。6人以上では後列のスポーン枠も使うが、今回の地形はP0。P1の外周デッキは、5対5の動線確認後に追加する。

## 試走

- 中央枠 `(X,Z)=(0,±50)` から、左右の幹線・サービス路を両陣営で比較する。歩行速度4.3 m/sでの概算は幹線14.3秒、サービス路21.6秒。経路の節点と計測手順はIssue #7に掲載。
- 中央から全スポーン枠への視線を確認する。試合開始前に旧試作を作成したワールドでは、旧外周の灰色コンクリートが取り除かれ、中央への通路が開くことも確認する。
- 内蔵GPUの720pクライアントで、10人が中央に集まる180秒を計測する。FPS、サーバーのTPSとp95 MSPT、実測人数と設定を残す。音声設定と検証はゲーム本体完成後に行う。

主な配置データは `src/main/java/io/github/mike3ex/districtfps/KanryuLayout.java`、ブロックの配置と試合への接続は同じディレクトリの `PrototypeArena.java`。
