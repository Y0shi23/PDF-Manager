# PDF File Manager

Android向けのファイルエクスプローラー＆PDF編集ツールアプリケーション

## 概要

このアプリケーションは、Androidデバイス上でファイルを管理し、PDFファイルの分割・結合・ページ並び替えなどの編集操作を行うことができます。

## 機能

### ファイルエクスプローラー
- ファイル・フォルダの一覧表示（リスト/グリッド切り替え可能）
- ファイルのソート（名前順、日付順、サイズ順）
- ファイルの選択・削除
- PDFファイルのプレビュー表示
- タブレット向け3ペインレイアウト対応

### PDF編集ツール
- **PDF分割**: PDFを1ページずつ、または指定ページ範囲で分割
- **PDF結合**: 複数のPDFファイルを1つに結合
- **ページ並び替え**: PDFのページ順序を変更

## 技術スタック

- **言語**: Kotlin
- **最小SDK**: 29 (Android 10)
- **ターゲットSDK**: 35 (Android 15)
- **アーキテクチャ**: MVVM (Model-View-ViewModel)
- **PDFライブラリ**: [PDFBox Android](https://github.com/TomRoush/PdfBox-Android) 2.0.27.0

### 主要ライブラリ
- AndroidX Lifecycle (ViewModel, LiveData)
- AndroidX Navigation
- Kotlin Coroutines
- ViewBinding
- Storage Access Framework (SAF)

## プロジェクト構成

```
app/src/main/java/com/tango/myapplication/
├── MainActivity.kt              # メインActivity（3ペイン/シングルペイン対応）
├── FileManager.kt               # ファイル操作管理
├── FileItem.kt                  # ファイル情報データクラス
├── PdfHelper.kt                 # PDF操作ヘルパー
├── adapter/
│   ├── FileAdapter.kt           # ファイルリスト用アダプター
│   ├── PdfFileAdapter.kt        # PDFファイル選択用アダプター
│   └── PdfPageAdapter.kt        # PDFページ表示用アダプター
├── factory/
│   ├── FileIconFactory.kt       # ファイルアイコン生成
│   ├── FileTypeFactory.kt       # ファイルタイプ判定
│   └── PdfToolFragmentFactory.kt # PDFツールFragment生成
├── fragment/
│   ├── FileExplorerFragment.kt  # ファイルエクスプローラー画面
│   ├── FilePreviewFragment.kt   # ファイルプレビュー画面
│   ├── PdfToolsFragment.kt      # PDFツール選択画面
│   ├── PdfSplitFragment.kt      # PDF分割画面
│   ├── PdfMergeFragment.kt      # PDF結合画面
│   └── PdfReorderFragment.kt    # ページ並び替え画面
└── viewmodel/
    ├── FileExplorerViewModel.kt # ファイルエクスプローラーViewModel
    ├── FilePreviewViewModel.kt  # プレビューViewModel
    └── FileExplorerViewModelFactory.kt
```

## セットアップ

### 必要条件
- Android Studio Ladybug (2024.2.1) 以降
- JDK 11以上

### ビルド手順

1. リポジトリをクローン
```bash
git clone <repository-url>
cd MyApplication3
```

2. Android Studioでプロジェクトを開く

3. Gradleの同期を実行

4. デバイスまたはエミュレータでビルド・実行

## 権限

アプリは以下の権限を使用します：

- `READ_EXTERNAL_STORAGE` (SDK 32以下)
- `WRITE_EXTERNAL_STORAGE` (SDK 32以下)
- `MANAGE_EXTERNAL_STORAGE` (SDK 30以上)

### Storage Access Framework (SAF)

Android 10以降のScoped Storage制限に対応するため、PDF出力時はStorage Access Framework (SAF) を使用してユーザーが明示的に選択したディレクトリに保存します。

## 使い方

### ファイルエクスプローラー
1. アプリを起動すると、ファイルエクスプローラー画面が表示されます
2. ファイルをタップして選択、長押しで複数選択が可能です
3. 右上のメニューから表示モード（リスト/グリッド）やソート順を変更できます

### PDF分割
1. 下部ナビゲーションから「PDFツール」を選択
2. 「PDF分割」を選択
3. 分割するPDFファイルを選択
4. 出力先フォルダを選択
5. 分割方法（1ページずつ/ページ範囲）を選択して実行

### PDF結合
1. 「PDF結合」を選択
2. 結合するPDFファイルを複数選択
3. 出力先フォルダと出力ファイル名を指定
4. 「結合」ボタンを押して実行

### ページ並び替え
1. 「ページ並び替え」を選択
2. PDFファイルを選択
3. ドラッグ＆ドロップでページ順序を変更
4. 保存先を指定して保存

## テスト

単体テストを実行するには：

```bash
./gradlew test
```

テストは以下をカバーしています：
- FileExplorerViewModel
- FilePreviewViewModel

## アーキテクチャ

### MVVM パターン

- **View (Fragment)**: UI表示とユーザー入力の処理
- **ViewModel**: UIロジックと状態管理
- **Model**: データ操作（FileManager, PdfHelper）

### コルーチン

ファイル操作やPDF処理などの重い処理は、Kotlin Coroutinesを使用してバックグラウンドスレッドで実行し、UIのブロッキングを防止しています。

### リソース管理

- Fragment破棄時の適切なクリーンアップ
- 一時ファイルの自動削除
- Bitmapリソースの適切な解放


## 貢献

1. このリポジトリをフォーク
2. フィーチャーブランチを作成 (`git checkout -b feature/amazing-feature`)
3. 変更をコミット (`git commit -m 'Add amazing feature'`)
4. ブランチにプッシュ (`git push origin feature/amazing-feature`)
5. プルリクエストを作成
