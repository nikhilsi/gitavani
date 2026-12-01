# App Store scripts

Used for iOS 1.2 on Dec 1, 2026. Dev tools only; nothing here ships.

- `asc.py`: a small App Store Connect API client. It signs with the team's API key in `~/.secrets/apple/` (see the pat-registry card). The key never goes in the repo.
- `submit_version.py`: creates or updates the version, sets What's New, the description and the promotional text from `appstore/metadata`, attaches the build, replaces both screenshot sets from `appstore/screenshots`, sets the review notes, and with `--submit` submits it for review. Set `VERSION` and `BUILD` first. Run with `python3 -I`.
- `ExportOptions.plist`: for `xcodebuild -exportArchive` to upload an archive (automatic signing, App Store Connect).
- `shoot.sh` and `reshoot.sh`: take the screenshots from a debug build in the simulator, using the app's debug launch aids. For iPad, build with `INFOPLIST_KEY_CFBundleDisplayName=GitaVani` so the status bar doesn't say "GitaVani (test)". Then `scripts/storeshot.swift` sizes each one for the store.

Upload, as run for 1.2 (the key ID and issuer are in the pat-registry card):

    xcodebuild -project ios/GitaVani/GitaVani.xcodeproj -scheme GitaVani -configuration Release \
      -destination 'generic/platform=iOS' -archivePath <dir>/GitaVani.xcarchive -allowProvisioningUpdates \
      -authenticationKeyPath ~/.secrets/apple/<key>.p8 -authenticationKeyID <key id> -authenticationKeyIssuerID <issuer> archive
    xcodebuild -exportArchive -archivePath <dir>/GitaVani.xcarchive -exportOptionsPlist scripts/appstore/ExportOptions.plist \
      -exportPath <dir>/export -allowProvisioningUpdates <same three key options>
