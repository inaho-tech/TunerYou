<p align="center"><img src="assets/tuneryou-keyline.svg" width="88" alt="TunerYouアプリアイコン"></p>
<h1 align="center">TunerYou</h1>
<p align="center">
  <strong>音楽を探す、聴く、歌詞を追う。</strong><br>
  曲の検索から再生、同期歌詞、ライブラリ管理までをまとめたAndroid音楽プレイヤーです。
</p>
<p align="center">日本語 · <a href="README.en.md">English</a></p>
<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&amp;logoColor=white" alt="Kotlin Compose">
</p>
<p align="center">
  <a href="https://github.com/inaho-tech/TunerYou/releases"><img src="https://img.shields.io/badge/Get%20it%20on-GitHub-181717?logo=github" alt="Get it on GitHub"></a>
</p>

## TunerYouについて

TunerYouは、YouTube Musicの曲やアーティストを探し、バックグラウンドで再生できるAndroidアプリです。対応する歌詞が見つかれば、再生に合わせて現在の行を表示します。

## プライバシーを中心にした設計

お気に入り、再生履歴、プレイリスト、オフラインデータは端末内に保存します。曲の検索・再生、ジャケットや歌詞の取得、更新確認には各提供元との通信が発生します。

## 主な機能

### 検索と再生

- 入力に応じた検索候補と、曲・アーティスト・プレイリストの検索
- バックグラウンド再生、再生キュー、シャッフル、リピート、速度調整
- 対応楽曲の同期歌詞、行タップによるシーク、文字サイズ調整

### ライブラリと設定

- お気に入り、再生履歴、プレイリスト、アーティストのフォロー
- オフラインでの音源とジャケットの表示・再生、取得できた歌詞の保存
- テーマ、フォント、動きの軽減、システムナビゲーションの非表示

## プロジェクト構成

```text
.
├── app/      Androidアプリ（Kotlin / Jetpack Compose）
├── assets/   README用アイコン
└── gradle/   Gradle Wrapper
```

## ビルド

Android Studio、JDK 17以上、Android SDK 36が必要です。

```powershell
.\gradlew.bat assembleDebug
```

APKは `app/build/outputs/apk/debug/app-debug.apk` に生成されます。

## アップデート

起動時と設定画面から [GitHub Releases](https://github.com/inaho-tech/TunerYou/releases) を確認できます。新しいバージョンがあれば、APKを取得してAndroidのインストーラーを開きます。初回は、この提供元からのアプリのインストールを許可してください。

公開版は初期版との更新互換性のため、開発用の署名鍵を使用しています。配布用ビルドには同じ鍵が必要です。リリースタグは `v0.2.1` の形式とし、更新ごとに `versionCode` を上げてください。

## 免責事項

TunerYouは独立して開発された非公式クライアントであり、Google LLC、YouTubeおよびその関連会社とは一切関係ありません。

本アプリは著作権侵害を目的としたものではありません。各サービスの利用規約および適用される法律を遵守し、再生や保存など、利用目的に応じた権限を有するコンテンツのみを利用してください。

配信元の仕様変更により、検索や再生が一時的に利用できなくなる場合があります。

権利者からのお問い合わせや削除要請は、[GitHub Issues](https://github.com/inaho-tech/TunerYou/issues) よりご連絡ください。

## ライセンス

TunerYouの配布条件は [GNU GPL v3](LICENSE) を参照してください。第三者コンポーネントに必要な表記は、アプリ内の「設定 → オープンソースライセンス」とAPK内に収録します。公開APKに対応するソースは、そのリリースタグを参照してください。

## 作者

[Inaho Tech](https://github.com/inaho-tech)
