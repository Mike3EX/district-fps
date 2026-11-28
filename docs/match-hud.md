# HUD用の試合状態

HUD担当（Issue #6）はクライアントのメインスレッドから `ClientMatchHud.current()` を参照します。Forgeの `districtfps:match_hud` チャネルで、サーバーが確定した状態を送ります。操作要求やサーバー側の判定はこのチャネルに含みません。

| 項目 | 値 |
| --- | --- |
| `phase` | `IDLE`、`PLAYING`、`FINISHED` |
| `team` | 自分のチーム。参加していなければ `NONE` |
| `amberScore`、`cobaltScore` | 両チームの確定得点 |
| `remainingSeconds` | 試合残り秒数。サーバーティックから切り上げ |
| `zone` | `NEUTRAL`、`CAPTURING`、`CONTESTED`、`HELD`、`VACANT` |
| `owner`、`capturing` | 占領済みのチーム、占領ゲージを進めたチーム。該当しなければ `NONE` |
| `capturePercent` | 占領ゲージを0–100の整数で表した値。争奪中は途中の値を保持 |
| `respawnSeconds` | 本人の復帰までの秒数。復帰待ちがなければ0 |
| `result` | 未確定は `NONE`、確定後は `AMBER`、`COBALT`、`DRAW` |

接続時と、試合開始・中止・終了・本人の撃破時に更新します。進行中は10サーバーティックごとに比較し、値が更新されたときに送ります。切断時はクライアント状態を初期化します。前の試合の結果は次の試合への切り替えで消えます。試合終了後も復帰待ちが残っている場合は本人のカウントが続きます。

既存の簡易表示は試作の確認に使えます。HUD担当はまずこの表の項目を使ってワイヤーフレームと状態別の表示を合わせてください。
