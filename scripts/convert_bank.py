#!/usr/bin/env python3
"""
Converts the embedded <script type="text/plain" id="bank"> question bank
from Fahamjak katsina-primary-cbt-offline (6).html into UTF-8 JSON for
app/src/main/assets/question_bank.json.

Preserves parser rule:
  field 1: question
  field 2: correct answer
  fields 3-5: distractors
  field 6: explanation
"""
import json
import os
import re
import sys

def convert(html_path: str, out_path: str) -> None:
    with open(html_path, "r", encoding="utf-8") as f:
        html = f.read()

    match = re.search(r'<script type="text/plain" id="bank">(.*?)</script>', html, re.S)
    if not match:
        raise ValueError("Could not locate <script type=\"text/plain\" id=\"bank\"> section.")

    raw = match.group(1).strip()
    subjects = []
    questions = []
    seen_index = {}
    current_subject = None

    for line in raw.splitlines():
        line = line.strip()
        if not line:
            continue
        if line.startswith("#"):
            current_subject = line[1:].strip()
            if current_subject not in subjects:
                subjects.append(current_subject)
            continue

        parts = line.split("|")
        if len(parts) != 6:
            raise ValueError(f"Expected 6 pipe-separated fields, got {len(parts)}: {line}")

        q, a, b, c, d, x = parts
        entry = {"q": q, "a": a, "o": [a, b, c, d], "x": x, "s": current_subject}
        if q in seen_index:
            questions[seen_index[q]] = entry
        else:
            seen_index[q] = len(questions)
            questions.append(entry)

    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    with open(out_path, "w", encoding="utf-8") as out:
        json.dump({"subjects": subjects, "questions": questions}, out, ensure_ascii=False)

    print(f"Exported {len(questions)} questions across {len(subjects)} subjects -> {out_path}")

if __name__ == "__main__":
    src = sys.argv[1] if len(sys.argv) > 1 else "katsina-primary-cbt-offline.html"
    dst = sys.argv[2] if len(sys.argv) > 2 else "app/src/main/assets/question_bank.json"
    convert(src, dst)
