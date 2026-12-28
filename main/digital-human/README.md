This document is a development document，If you need to deploy a small mind service，[Click here to see deployment tutorials](../../README.md#%E9%83%A8%E7%BD%B2%E6%96%87%E6%A1%A3)

If you need to view the deployment of one-stop digital personnel、Kiosk Fullscreen start and system environment configuration，[Click here to see the One Flight Deployment Guide](../../docs/all-in-one-digital-human-setup.md)

If you need to view the awakening model download、Run-time configuration and detailed instructions，[Click here to see the awakening theme document](../../docs/digital-human-wakeword.md)

# Project Introduction

digital-human It's an independent digital test module.，Provides local test pages Noodles.、Front-end interactive resources、Awakening Word Running and Event Bridge，It's used to re-engineer an interactive digital link.。

# Quick Start

Installation Dependence：

```bash
pip install -r wakeword_runtime/requirements.txt
```

Start Module：

```bash
python start.py
```

# Address

Accessible after startup：

- Page Address：http://127.0.0.1:8006/index.html
- Event Bridge Address：ws://127.0.0.1:8006/wakeword-ws
- Health screening：http://127.0.0.1:8006/health

# Contents

- `start.py`：Module Launch Entry
- `index.html`：Digital Test Page Entry
- `wakeword_runtime`：Local Awakening Word Run and Configure Directory
- `js`、`css`：Scripts and Styles Before Pages
- `images`、`resources`：Page Resource File

# Relevant documents

- Guide to One Flight Deployment：Applicable x86 All equipment deployed on land、Kiosk Show and open self-start configuration
	[../../docs/all-in-one-digital-human-setup.md](../../docs/all-in-one-digital-human-setup.md)
- Awakening Word Theme Document：For the Awakening Word Model Download、Runtime Configuration and Local Debug Description
	[../../docs/digital-human-wakeword.md](../../docs/digital-human-wakeword.md)
