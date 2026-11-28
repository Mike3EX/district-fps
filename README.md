# District FPS

近未来の市街地を舞台に、25対25で遊ぶエリア争奪FPS。最初の試作は、Forge専用サーバーへの接続とチーム通話の確認です。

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
3. 別の端末から `.\gradlew.bat runClient` で開発クライアントを起動します。複数人で接続を確認する場合は、次節のCurseForgeプロファイルと各自のMinecraftアカウントを使います。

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

合否とログの要点は [試作の受け入れ確認](https://github.com/Mike3EX/district-fps/issues/1) に残します。試合用マップ、拠点と得点、ゲーム用HUDは次の試作で追加します。

## 5人で引き継ぐ

主担当は、Forge・サーバー、入力・描画、ルール・HUD、マップ・音、ビルド・QAを目安に分担します。Issueごとに引き継ぎ先も決めます。途中で交代するときは同じ作業ブランチとDraft PRを使い、[開発手順](AGENTS.md) とPRテンプレートの引き継ぎ欄に従います。

## 参照

- [Forge 1.20.1のダウンロード](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html)
- [Simple Voice Chat 2.6.22のForge版](https://www.curseforge.com/minecraft/mc-mods/simple-voice-chat/files/8601186)
- [Simple Voice Chatのサーバー設定](https://modrepo.de/minecraft/voicechat/wiki/server_config)
