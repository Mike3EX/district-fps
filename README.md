# District FPS

近未来の市街地を舞台に、25対25で遊ぶエリア争奪FPS。現在の試作では、中央の1拠点を取り合う試合をForge専用サーバーで開始できます。

## 開発環境

| 項目 | バージョン |
| --- | --- |
| Minecraft Java Edition | 1.20.1 |
| Forge | 47.4.28 |
| JDK | 64ビット Java 17 |
| Gradle | 8.8（Gradle Wrapper） |
| Simple Voice Chat | 2.6.22（Forge版） |

各自のGitHubアカウントにリポジトリへの書き込み権限が付いたら、クローンしてビルドします。Gradle Wrapperが初回に必要な依存関係を取得します。

```powershell
git clone https://github.com/Mike3EX/district-fps.git
cd district-fps
java -version
.\gradlew.bat build
```

macOS・Linuxでは `./gradlew build` を使用します。MODのJARは `build/libs/districtfps-*.jar` に出力されます。

## ローカル起動

1. Windowsでは `.\gradlew.bat runServer` を実行します。
2. 初回に `run-server/eula.txt` が生成されます。Minecraft EULAを読み、同意する場合は `eula=true` にして再起動します。
3. 別の端末から `.\gradlew.bat runClient` で開発クライアントを起動します。複数人で接続を確認する場合は、後述のCurseForgeプロファイルと各自のMinecraftアカウントを使います。

## 中央1拠点を2人で試す

1. 専用サーバーに2人で接続します。サーバーとクライアントはこのプロジェクトの同じ版を使用します。
2. サーバーのコンソールで、実際のプレイヤー名を順に指定します。ゲーム内なら管理権限レベル2以上で先頭に `/` を付けます。

```text
districtmatch start PlayerOne PlayerTwo
districtmatch status
```

AmberとCobaltは専用テスト街区の反対側に移動し、アドベンチャーモードになります。中央の黄色い床が唯一の拠点です。専用HUDの上部に両チームの得点、残り時間、占領状況と進捗が表示されます。終了時にはHUDとチャットで試合結果を確認できます。終了後はその場で次の試合を開始できます。進行中の試合を中止するには `districtmatch stop` を使用します。

試合中に撃破された選手は観戦状態になり、占領判定から外れます。専用HUDに復帰までの秒数が表示され、8秒後に試合開始時の自陣の位置へ自動で戻ります。待機中に切断しても元の復帰時刻を保持し、復帰時刻を過ぎてから接続した場合は自陣に戻ります。管理者は試作中の撃破を `kill PlayerOne` で確認できます。

片方のチームの生存者だけが5秒間エリア内にいると確保できます。確保側だけがエリア内にいる間は毎秒1点です。争奪中・無人・奪取中は加点が停止します。争奪中は占領ゲージを保持し、無人になるか占領を進めるチームが変わるとリセットします。先に180点で勝利し、10分で時間切れになった場合は高得点側の勝利、同点なら引き分けです。

短い試合で確認する場合は、サーバーを停止してワールド内の `serverconfig/districtfps-match.toml` を編集します。開発用の既定パスは `run-server/world/serverconfig/districtfps-match.toml` です。

```toml
[match]
captureSeconds = 2
winningScore = 3
durationSeconds = 45
```

2人で片方だけの占領、両方がいるときの得点停止、相手の奪取、試合終了を順に確認します。ルール単体テストは `.\gradlew.bat test`（macOS・Linuxでは `./gradlew test`）で実行できます。

画面実装が参照する項目は [HUD用の試合状態](docs/match-hud.md) を確認してください。

## シームの射撃を2人で試す

試合中の生存参加者は、攻撃キー（初期設定は左クリック）を押し続けると射撃し、初期設定の `R` でリロードできます。リロード完了後は攻撃キーを押し直します。装弾数と命中表示はサーバーの確定値です。SEAMのダメージ4 HP、装弾24発と予備48発、射程24ブロック、発射間隔4ティック、リロード36ティックはプレイテスト用の仮値です。 試合中にアリーナにいる参加者は、満腹度による自然回復が止まります。「字幕を表示」が有効な間は、武器HUDを試合情報の下の左側に表示します。

| 操作 | 期待結果 |
| --- | --- |
| 射程内の敵に連射 | 最大20 HPの敵は5発で撃破。射撃時の音と光は入力直後、命中と撃破の表示は確定応答後。 |
| 敵との間に試験用の壁を置いて射撃し、その後に壁を外す | 壁があると残弾だけ減る。壁を外すと敵に命中。3人で試せる場合は、味方が手前でも貫通しないことを確認する。 |
| 装弾を撃ち切り、攻撃キーを押し直してから `R` | 空撃ち音、リロード進捗、24 / 24の順に確認。リロード中の射撃は発生しない。 |
| 中央拠点でリロード中の敵を撃破 | 即座に占領判定から外れ、武器表示が消える。観戦中は射撃・リロードなし。8秒（160サーバーティック）後に自陣へ24 / 48で復帰する。待機中の再接続でも期限を引き継ぐ。 |

## 3人でのチーム通話確認

1. サーバーと参加者のCurseForgeプロファイルに、同じForge版のSimple Voice Chatとビルド済みのDistrict FPSを入れます。開発用の `runServer` と `runClient` にはGradleが音声MODを追加します。
2. 別回線から接続する場合、ホスト側でゲーム用の既定ポート `25565/TCP` と音声用の `24454/UDP` を許可します。音声のグループ機能は `enable_groups=true` にします。初回は各クライアントでマイク、出力、プッシュ・トゥ・トークのキーを設定します。
3. 3人全員が接続したら、サーバーのコンソールで実際のプレイヤー名を使って割り当てます。

```text
districtvoice assign amber PlayerOne
districtvoice assign amber PlayerTwo
districtvoice assign cobalt PlayerThree
```

4. Amberの2人で通話でき、近くにいるCobaltには聞こえないことを確認します。別チームへの割り当て直後、リスポーン後、再接続後も相手を確認します。チーム割り当ては試作サーバーの起動中に保持されます。再起動後はコンソールから割り当て直します。

合否とログの要点は [試作の受け入れ確認](https://github.com/Mike3EX/district-fps/issues/1) に残します。試合開始時の音声グループ連動は次の段階です。この試作で通話を使う場合は上の音声割り当てコマンドを併用します。

## 5人で引き継ぐ

主担当は、Forge・サーバー、入力・描画、ルール・HUD、マップ・音、ビルド・QAを目安に分担します。Issueごとに引き継ぎ先も決めます。途中で交代するときは同じ作業ブランチとDraft PRを使い、[開発手順](AGENTS.md) とPRテンプレートの引き継ぎ欄に従います。

## 参照

- [Forge 1.20.1のダウンロード](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html)
- [Simple Voice Chat 2.6.22のForge版](https://www.curseforge.com/minecraft/mc-mods/simple-voice-chat/files/8601186)
- [Simple Voice Chatのサーバー設定](https://modrepo.de/minecraft/voicechat/wiki/server_config)
