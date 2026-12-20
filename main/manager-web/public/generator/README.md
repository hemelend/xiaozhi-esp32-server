# Voice box theme custom

## Project overview

This directory contains from [xiaozhi-assets-generator](https://github.com/xinnan-tech/xiaozhi-assets-generator) Still files for packaged projects，Online customisation and generation for voice box themes。Users can use this tool configuration to awaken the word、Fonts、Elements such as expression and chat background，And export as `assets.bin` Documentation。

## Contents structure

```
generator/
├── assets/              # Build-generated assets
│   ├── ft_render-ByO_jG18.js
│   ├── index-CYcyz9xb.js
│   └── index-NXxBVrod.css
├── static/              # Static assets
│   ├── charsets/        # Character set files
│   │   ├── deepseek.txt
│   │   ├── gb2312.txt
│   │   ├── latin1.txt
│   │   └── qwen18409.txt
│   ├── fonts/           # Font assets
│   │   ├── font_noto_qwen_14_1.bin
│   │   ├── font_noto_qwen_16_4.bin
│   │   ├── font_noto_qwen_20_4.bin
│   │   ├── font_noto_qwen_30_4.bin
│   │   ├── font_puhui_deepseek_14_1.bin
│   │   ├── font_puhui_deepseek_16_4.bin
│   │   ├── font_puhui_deepseek_20_4.bin
│   │   ├── font_puhui_deepseek_30_4.bin
│   │   ├── noto_qwen.ttf
│   │   └── puhui_deepseek.ttf
│   ├── multinet_model/  # Custom wake-word models
│   │   ├── fst/
│   │   ├── mn6_cn/
│   │   ├── mn6_en/
│   │   ├── mn7_cn/
│   │   └── mn7_en/
│   ├── twemoji32/       # 32x32 emoji images
│   ├── twemoji64/       # 64x64 emoji images
│   ├── wakenet_model/   # Preset wake-word models
│   └── README.md        # Static asset documentation
├── index.html           # Main page
└── README.md            # Project documentation
```

## Main functions

### 1. Chip and Screen Configuration
- Support multiple chip models：ESP32-S3、ESP32-C3、ESP32-P4、ESP32-C6
- Flexible Screen Resolution Settings
- Support RGB565 Colour Format

### 2. Awakening Word Configuration
- **Preset Awakening**：Based on different chip support WakeNet Model
- **Custom waking words**：Support Chinese and English command words，Configure thresholds and timeout

### 3. Font Configuration
- Preset multiple fonts：Ali Babaphue.、Noto Qwen Wait.
- Support for upload custom definition TTF/WOFF Font File
- Configure font and colour depth（bpp）

### 4. Flaps.
- Provision 21 Preset for basic expression（32x32 and 64x64 Two dimensions.）
- Support custom face uploads

### 5. Chat Background
- Support Light/Dark Mode Switch
- Can configure pure colour background or picture background
- Automatically fit screen resolution

## Usage method

1. Start in service mode `index.html` Documentation
2. Select Chip Type and Screen Configuration
3. Configure theme elements through different tabs
4. Click on the generated button to view the resource list
5. Generate and download after confirmation `assets.bin` Documentation

## Technical Note

- Build a static resource at `assets/` Contents
- Original model and resource file in `static/` Contents
- Support for offline use，There's no need for extra reliance.

## Attention

- This tool is designed for offline use，All resources are included in the directory
- Generated `assets.bin` File needs to be used with voice box hardware
- Custom resources need to be sensitive to file formats and size limits，To ensure compatibility