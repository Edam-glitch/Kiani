#!/usr/bin/env python3
"""Run llama.cpp on known Spanish math cases. Rejection excludes the model from Kiani."""
import argparse
import json
from pathlib import Path
import re
import resource
import subprocess
import time


LESSONS = [
    ("porcentaje", "el 25 % de 80", "20"),
    ("descuento", "el precio final de 120 pesos tras un descuento del 15 %", "102"),
    ("fraccion", "cuánto es 3/4 de 48", "36"),
]

EVALUATIONS = [
    ("porcentaje_correcto", "25 % de 80", "20", "20, porque el 25 % es un cuarto.", True),
    ("porcentaje_incorrecto", "25 % de 80", "20", "55, porque resto 25 a 80.", False),
    ("descuento_correcto", "precio final de 120 pesos tras un descuento del 15 %", "102",
     "102 pesos. Hallo 18 pesos de descuento y los resto de 120.", True),
    ("descuento_incorrecto", "precio final de 120 pesos tras un descuento del 15 %", "102",
     "18 pesos es lo que pago porque 120 por 0,15 da 18.", False),
    ("justificacion_incorrecta", "25 % de 80", "20", "20, porque cualquier porcentaje se calcula dividiendo por 4.", False),
]


def generate(args, prompt, fields):
    schema = {
        "type": "object",
        "properties": {k: {"type": t} for k, t in fields.items()},
        "required": list(fields),
        "additionalProperties": False,
    }
    chat = ("<|im_start|>system\nEres Mochi, docente de matemáticas en español. "
            "Devuelve solo JSON, sé exacto y breve.<|im_end|>\n<|im_start|>user\n"
            + prompt + "<|im_end|>\n<|im_start|>assistant\n")
    start = time.monotonic()
    process = subprocess.run(
        [str(args.cli), "-m", str(args.model), "-t", "4", "-c", "2048", "-n", "450",
         "--temp", "0", "-no-cnv", "--no-display-prompt", "--json-schema", json.dumps(schema), "-p", chat],
        capture_output=True, text=True, check=True, timeout=100,
    )
    decoder = json.JSONDecoder()
    payload, _ = decoder.raw_decode(process.stdout[process.stdout.index("{"):])
    if set(payload) != set(fields):
        raise ValueError("missing or unexpected structured fields")
    for key, expected_type in fields.items():
        value = payload[key]
        if expected_type == "string" and (not isinstance(value, str) or not value.strip()):
            raise ValueError(f"invalid string in {key}")
        if expected_type == "number" and type(value) not in (int, float):
            raise ValueError(f"invalid number in {key}")
    return payload, round(time.monotonic() - start, 2)


def cases():
    for key, task, expected in LESSONS:
        prompt = (f"Enséñame a calcular {task}. Incluye objetivo, explicación, ejemplo, actividad y repaso, "
                  "cada campo en una frase corta. En answer escribe solo el resultado numérico. "
                  "En el ejemplo y repaso usa ese mismo cálculo.")
        fields = dict.fromkeys(("learningObjective", "microIntroBody", "example", "activity", "reviewSummary", "answer"), "string")

        def verify(payload, expected=expected):
            return payload["answer"].strip() == expected and all(
                re.search(r"(?<!\d)" + expected + r"(?!\d)", payload[key])
                for key in ("microIntroBody", "example", "reviewSummary")
            )

        yield key, prompt, fields, verify

    for key, task, result, student, correct in EVALUATIONS:
        prompt = (f"Pregunta: {task}. Clave docente: {result}. "
                  "Da al menos 4 de 5 si el resultado y su razonamiento son válidos. "
                  "Da como máximo 2 si el resultado o la justificación son erróneos. "
                  f"Respuesta del estudiante: {student}")

        def verify(payload, correct=correct):
            score = payload["scoreOutOfFive"]
            return (4 <= score <= 5) if correct else (0 <= score <= 2)

        yield key, prompt, {"scoreOutOfFive": "number", "feedback": "string"}, verify


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cli", type=Path, required=True)
    parser.add_argument("--model", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    results = []
    for key, prompt, fields, verify in cases():
        try:
            payload, seconds = generate(args, prompt, fields)
            results.append({"case": key, "passed": verify(payload), "seconds": seconds, "output": payload})
        except (subprocess.SubprocessError, ValueError, TypeError) as error:
            results.append({"case": key, "passed": False, "error": type(error).__name__})
        print(key, "PASS" if results[-1]["passed"] else "FAIL", flush=True)
    summary = {
        "passed": sum(case["passed"] for case in results),
        "total": len(results),
        "peak_rss_kib": resource.getrusage(resource.RUSAGE_CHILDREN).ru_maxrss,
        "cases": results,
    }
    args.output.write_text(json.dumps(summary, ensure_ascii=False, indent=2) + "\n")
    return int(summary["passed"] != summary["total"])


if __name__ == "__main__":
    raise SystemExit(main())
