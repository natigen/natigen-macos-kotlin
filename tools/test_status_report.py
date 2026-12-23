import json
import unittest
from pathlib import Path

from status_report import classify, owners

ROOT = Path(__file__).resolve().parent.parent


def load(name):
    return json.loads((ROOT / name).read_text())


def manifest(*names, missing=()):
    headers = [{"name": name, "status": "candidate-not-validated"} for name in names]
    return {"versions": {"sdk": "1"}, "standalone": {"headers": []},
            "frameworks": [{"framework": "Demo", "status": "candidate", "headers": headers, "headers_without_provider": {"macos_arm64": list(missing)}}]}


class StatusReportTest(unittest.TestCase):
    def test_committed_report_is_current_and_final(self):
        report = classify(load("inventory/sdk-27.3.json"), load("tools/frameworks.json"), load("tools/unbound_headers.json"))
        self.assertEqual(report, load("inventory/status.json"))
        for item in report["frameworks"] + report["standalone"]:
            self.assertIn(item["status"], {"platform", "generated", "waiting", "not-bindable"})
            for status in {"waiting", "not-bindable"} & set(item["headers"]):
                self.assertTrue(all(item["reasons"][status]), item["name"])

    def test_header_without_a_decision_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "No final status for frameworks/Demo/new.h"):
            classify(manifest("new.h", missing=["new.h"]), {}, [])

    def test_rule_that_matches_nothing_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "match nothing"):
            classify(manifest("a.h"), {}, [{"status": "not-bindable", "reason": "old", "paths": ["frameworks/Gone/*"]}])

    def test_generated_header_wins_over_the_provider(self):
        report = classify(manifest("a.h", "b.h", missing=["a.h"]), {"demo": {"framework": "Demo", "header": "a.h"}}, [])
        self.assertEqual(report["frameworks"][0]["headers"], {"generated": 1, "platform": 1})
        self.assertEqual(report["frameworks"][0]["status"], "generated")

    def test_two_modules_cannot_own_one_header(self):
        with self.assertRaisesRegex(ValueError, "belongs to both"):
            owners({"one": {"framework": "Demo", "header": "a.h"}, "two": {"framework": "Demo", "header": "a.h"}})


if __name__ == "__main__":
    unittest.main()
