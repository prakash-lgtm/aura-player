# AuraPlayer

AuraPlayer is currently an Android audio/video player prototype. It is **not production-ready**, does not currently provide VLC-like universal format support, and its existing “Private Vault” is not real encryption.

Development must follow the indexed documentation in [docs/README.md](docs/README.md).

Start with:

1. [Product definition](docs/01-product-definition.md)
2. [Current-state assessment](docs/02-current-state.md)
3. [Playback and decoder strategy](docs/06-playback-formats-decoders.md)
4. [Implementation roadmap](docs/11-implementation-roadmap.md)
5. [Testing and quality strategy](docs/12-testing-quality.md)

The `web_preview` directory is a non-functional UI mockup, not the Android application or a production website. See [its documentation](docs/03-web-preview.md).

## Important current limitation

The checked-in Gradle wrapper is incomplete because `gradle-wrapper.jar` is missing. Phase 0 of the roadmap restores a reproducible build before feature development continues.

