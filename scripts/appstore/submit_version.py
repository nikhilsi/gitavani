"""Prepare (and with --submit, submit) a GitaVani version for App Store review through the App Store Connect API.
Used for 1.2 (build 10) on Dec 1, 2026 and 1.2.1 (build 11) on Dec 9, 2026. Set VERSION and BUILD below first. The key lives in ~/.secrets/apple (asc.py).

Steps, each idempotent:
  1. The VERSION App Store version (created if missing), released automatically after approval.
  2. en-US: What's New, description, promotional text from appstore/metadata.
  3. Build BUILD attached.
  4. Screenshots: both sets (APP_IPHONE_67, APP_IPAD_PRO_3GEN_129) replaced with appstore/screenshots.
  5. Review notes from appstore/metadata/review_notes.txt.
  6. --submit: a review submission with this version, submitted.
"""
import hashlib, json, os, sys, time, urllib.request
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import asc

REPO = os.path.expanduser("~/src/gh/gitavani")
APP = "6759077934"
VERSION = "1.2.1"   # the version to create or update
BUILD = "11"        # the uploaded build to attach
SETS = {"APP_IPHONE_67": "appstore/screenshots/iphone-6.9", "APP_IPAD_PRO_3GEN_129": "appstore/screenshots/ipad-13"}


def ok(status, data, what):
    if status >= 300:
        print("FAILED", what, status, json.dumps(data)[:1500])
        sys.exit(1)
    return data


def text(name):
    with open(os.path.join(REPO, "appstore/metadata", name), encoding="utf-8") as f:
        return f.read().strip()


def version_id():
    d = ok(*asc.call("GET", f"/v1/apps/{APP}/appStoreVersions?filter[platform]=IOS&limit=10"), "versions")
    for v in d["data"]:
        if v["attributes"]["versionString"] == VERSION:
            return v["id"]
    body = {"data": {"type": "appStoreVersions",
                     "attributes": {"platform": "IOS", "versionString": VERSION, "releaseType": "AFTER_APPROVAL"},
                     "relationships": {"app": {"data": {"type": "apps", "id": APP}}}}}
    return ok(*asc.call("POST", "/v1/appStoreVersions", body), "create version")["data"]["id"]


def main(submit):
    vid = version_id()
    ok(*asc.call("PATCH", f"/v1/appStoreVersions/{vid}",
                 {"data": {"type": "appStoreVersions", "id": vid, "attributes": {"releaseType": "AFTER_APPROVAL"}}}),
       "release type")
    print("version", VERSION, vid)

    locs = ok(*asc.call("GET", f"/v1/appStoreVersions/{vid}/appStoreVersionLocalizations"), "localizations")["data"]
    loc = next(l for l in locs if l["attributes"]["locale"] == "en-US")
    ok(*asc.call("PATCH", f"/v1/appStoreVersionLocalizations/{loc['id']}",
                 {"data": {"type": "appStoreVersionLocalizations", "id": loc["id"],
                           "attributes": {"whatsNew": text("release_notes.txt"), "description": text("description.txt"),
                                          "promotionalText": text("promotional_text.txt")}}}), "texts")
    print("texts set")

    builds = ok(*asc.call("GET", f"/v1/builds?filter[app]={APP}&filter[version]={BUILD}"
                                 f"&filter[preReleaseVersion.version]={VERSION}"), "build")["data"]
    bid = builds[0]["id"]
    ok(*asc.call("PATCH", f"/v1/appStoreVersions/{vid}/relationships/build", {"data": {"type": "builds", "id": bid}}),
       "attach build")
    print("build", BUILD, "attached", bid)

    sets = ok(*asc.call("GET", f"/v1/appStoreVersionLocalizations/{loc['id']}/appScreenshotSets"), "sets")["data"]
    for display, folder in SETS.items():
        found = next((s for s in sets if s["attributes"]["screenshotDisplayType"] == display), None)
        if found is None:
            body = {"data": {"type": "appScreenshotSets", "attributes": {"screenshotDisplayType": display},
                             "relationships": {"appStoreVersionLocalization": {
                                 "data": {"type": "appStoreVersionLocalizations", "id": loc["id"]}}}}}
            found = ok(*asc.call("POST", "/v1/appScreenshotSets", body), "create set")["data"]
        old = ok(*asc.call("GET", f"/v1/appScreenshotSets/{found['id']}/appScreenshots"), "old shots")["data"]
        for shot in old:
            ok(*asc.call("DELETE", f"/v1/appScreenshots/{shot['id']}"), "delete shot")
        files = sorted(f for f in os.listdir(os.path.join(REPO, folder)) if f.endswith(".png"))
        for name in files:
            path = os.path.join(REPO, folder, name)
            data = open(path, "rb").read()
            body = {"data": {"type": "appScreenshots", "attributes": {"fileName": "gv12-" + name, "fileSize": len(data)},
                             "relationships": {"appScreenshotSet": {"data": {"type": "appScreenshotSets", "id": found["id"]}}}}}
            shot = ok(*asc.call("POST", "/v1/appScreenshots", body), "reserve " + name)["data"]
            for op in shot["attributes"]["uploadOperations"]:
                chunk = data[op["offset"]:op["offset"] + op["length"]]
                req = urllib.request.Request(op["url"], data=chunk, method=op["method"],
                                             headers={h["name"]: h["value"] for h in op["requestHeaders"]})
                urllib.request.urlopen(req, timeout=120).read()
            ok(*asc.call("PATCH", f"/v1/appScreenshots/{shot['id']}",
                         {"data": {"type": "appScreenshots", "id": shot["id"],
                                   "attributes": {"uploaded": True, "sourceFileChecksum": hashlib.md5(data).hexdigest()}}}),
               "commit " + name)
        print(display, "replaced:", len(old), "old,", len(files), "new")

    detail = asc.call("GET", f"/v1/appStoreVersions/{vid}/appStoreReviewDetail")
    notes = text("review_notes.txt")
    if detail[0] == 200 and detail[1] and detail[1].get("data"):
        rid = detail[1]["data"]["id"]
        ok(*asc.call("PATCH", f"/v1/appStoreReviewDetails/{rid}",
                     {"data": {"type": "appStoreReviewDetails", "id": rid, "attributes": {"notes": notes}}}), "notes")
    else:
        prev = ok(*asc.call("GET", "/v1/appStoreVersions/8413d3a3-c270-4dd7-aa74-b7e2b9d2f156/appStoreReviewDetail"),
                  "1.1 review detail")["data"]["attributes"]
        attrs = {k: prev[k] for k in ("contactFirstName", "contactLastName", "contactPhone", "contactEmail",
                                      "demoAccountRequired") if k in prev}
        attrs["notes"] = notes
        ok(*asc.call("POST", "/v1/appStoreReviewDetails",
                     {"data": {"type": "appStoreReviewDetails", "attributes": attrs,
                               "relationships": {"appStoreVersion": {"data": {"type": "appStoreVersions", "id": vid}}}}}),
           "create review detail")
    print("review notes set")

    if not submit:
        print("prepared; not submitted")
        return
    sub = ok(*asc.call("POST", "/v1/reviewSubmissions",
                       {"data": {"type": "reviewSubmissions", "attributes": {"platform": "IOS"},
                                 "relationships": {"app": {"data": {"type": "apps", "id": APP}}}}}), "review submission")["data"]
    ok(*asc.call("POST", "/v1/reviewSubmissionItems",
                 {"data": {"type": "reviewSubmissionItems",
                           "relationships": {"reviewSubmission": {"data": {"type": "reviewSubmissions", "id": sub["id"]}},
                                             "appStoreVersion": {"data": {"type": "appStoreVersions", "id": vid}}}}}),
       "submission item")
    ok(*asc.call("PATCH", f"/v1/reviewSubmissions/{sub['id']}",
                 {"data": {"type": "reviewSubmissions", "id": sub["id"], "attributes": {"submitted": True}}}), "submit")
    print("SUBMITTED for review", sub["id"], time.strftime("%H:%M:%S"))


if __name__ == "__main__":
    main("--submit" in sys.argv)
