# Contributing

Start with the [code map](docs/ARCHITECTURE.md) and [build guide](docs/BUILDING.md). Use a branch in your fork and run a debug build. No production secrets are required.

- Keep API 23 working. Guard newer platform calls and exercise the older path on a Marshmallow emulator.
- Keep media scans, network access and bitmap decoding off the main thread. Bound bitmap sizes and avoid periodic work while idle.
- Run `bash scripts/unit.sh`, `bash build.sh` and `python3 scripts/check.py`. Exercise affected flows in the Android 6 workflow.
- In a pull request, describe the behavior, relevant tests and compact APK size change. Include screenshots for UI changes. Omit private paths and personal music metadata.

For independent distribution see [forking](docs/FORKING.md). For sensitive bugs see [security](SECURITY.md).
