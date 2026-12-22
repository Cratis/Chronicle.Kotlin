#!/usr/bin/env python3
# Copyright (c) Cratis. All rights reserved.
# Licensed under the MIT license. See LICENSE file in the project root for full license information.

import re
import shutil
import subprocess
import sys
import textwrap
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[1]
SNIPPET_ROOT = REPO_ROOT / "Documentation" / "client-snippets"
JAVA_SNIPPET_ROOT = REPO_ROOT / "Documentation" / "client-snippets-java"
# Generated sources compile through the :Testing module rather than :Source. Testing depends on
# Source (api(project(":Source"))), so Testing's test classpath is a strict superset of Source's -
# every public Source type is still visible - and it additionally exposes the Testing module's own
# types (EventScenario, ReadModelScenario, ...), which client-snippets/testing/** needs and which
# :Source:compileTestKotlin structurally can never see (Source has no dependency on Testing - that
# direction would be circular).
CLIENT_SNIPPET_GROUPS = REPO_ROOT / "Documentation" / "client-snippet-groups.txt"
GENERATED_KOTLIN_SOURCE_ROOT = REPO_ROOT / "Testing" / "src" / "test" / "kotlin" / "documentationClientSnippets"
GENERATED_JAVA_SOURCE_ROOT = REPO_ROOT / "Testing" / "src" / "test" / "java" / "io" / "cratis" / "chronicle" / "documentation"
FENCE_RE = re.compile(r"```([^\s`]+)[^\n]*\n(.*?)\n```", re.DOTALL)
UNSUPPORTED_SNIPPET_MARKER = "does not support this workflow yet"

# --- Documentation page snippets -------------------------------------------
# The client-snippets folders above feed the shared Chronicle docs. The pages
# under Documentation/ (get-started, guides, reference) are separate, and used
# to be unchecked — which is how they drifted to referencing APIs that no
# longer existed. Every kotlin/java fence on those pages now carries a
# `<!-- validate: ... -->` directive and is compiled here too.
PAGE_ROOT = REPO_ROOT / "Documentation"
PAGE_EXCLUDED_DIRS = {"client-snippets", "client-snippets-java"}
GENERATED_PAGE_SOURCE = REPO_ROOT / "Testing" / "src" / "test" / "kotlin" / "DocumentationPageSnippetCompilation.kt"
GENERATED_PAGE_JAVA_ROOT = REPO_ROOT / "Testing" / "src" / "test" / "java" / "io" / "cratis" / "chronicle" / "documentation" / "pages"
PAGE_JAVA_PACKAGE = "io.cratis.chronicle.documentation.pages"
# Kotlin and Java page snippets declare the same type names (EmployeeHired,
# EmployeeProfile, ...) as two language variants of one example, so they need
# separate packages to coexist in the same compilation.
PAGE_KOTLIN_PACKAGE = "io.cratis.chronicle.documentation.kotlinpages"
PAGE_DIRECTIVE_RE = re.compile(r"<!--\s*validate:\s*([^>]*?)\s*-->")
PAGE_FENCE_RE = re.compile(r"^```(kotlin|java)\b", re.M)

# Values a `needs=` list may request, and how each is declared per language.
PAGE_PRELUDES = {
    "kotlin": {
        "client": 'val client: io.cratis.chronicle.ChronicleClient = error("compile-only")',
        "store": 'val store: io.cratis.chronicle.EventStore = error("compile-only")',
        # Kotlin has no blocking store - the name exists so a Java fence can ask for one.
        "blockingStore": 'val store: io.cratis.chronicle.EventStore = error("compile-only")',
        "employeeId": 'val employeeId: String = "emp-001"',
    },
    "java": {
        "client": "io.cratis.chronicle.ChronicleClient client = null;",
        "store": "io.cratis.chronicle.EventStore store = null;",
        "blockingStore": "io.cratis.chronicle.java.BlockingEventStore store = null;",
        "employeeId": 'String employeeId = "emp-001";',
    },
}

BODY_SNIPPETS = {
    "get-started/client-flow": "",
    "events/appending/schema-validation": """
        val store: IEventStore = error("compile-only snippet dependency")
        val eventSourceId = "order-123"
        val customerId = "customer-42"
        val total = 42.0
    """,
    "read-models/getting-single-instance/basic": """
        val store: IEventStore = error("compile-only snippet dependency")
        val accountId = "account-42"
    """,
    "site-concepts/projections-and-read-models/get-instance": """
        val eventStore: IEventStore = error("compile-only snippet dependency")
        val bookId = "book-42"
    """,
}

# The cratis.io Concepts guides (site-concepts/<page>/...) reuse type names such as
# BookBorrowed and DepositMade across pages with different shapes, and the snippets of one
# page reference each other. Each page therefore compiles in a generated package of its own,
# so the rendered snippets keep the exact type names the page's prose uses. The Kotlin and
# Java variants of one page declare the same names, so they get separate package roots.
SITE_CONCEPTS_PREFIX = "site-concepts/"
SITE_CONCEPTS_KOTLIN_PACKAGE = "io.cratis.chronicle.documentation.kotlinsiteconcepts"
SITE_CONCEPTS_JAVA_PACKAGE = "io.cratis.chronicle.documentation.siteconcepts"
GENERATED_SITE_CONCEPTS_DIR = REPO_ROOT / "Testing" / "src" / "test" / "kotlin"
GENERATED_SITE_CONCEPTS_JAVA_ROOT = GENERATED_JAVA_SOURCE_ROOT / "siteconcepts"


def site_concepts_page(relative_path: str) -> str | None:
    if not relative_path.startswith(SITE_CONCEPTS_PREFIX):
        return None
    return re.sub(r"[^a-z0-9]", "", relative_path[len(SITE_CONCEPTS_PREFIX):].split("/", 1)[0].lower())


def snippet_files(root: Path) -> list[Path]:
    if not root.exists():
        return []

    files = sorted([*root.rglob("*.md"), *root.rglob("*.mdx")])
    snippets = {}
    for path in files:
        key = snippet_key(path, root)
        if key in snippets:
            raise ValueError(f"Duplicate client snippet {key}: {snippets[key]} and {path.relative_to(REPO_ROOT)}")
        snippets[key] = path.relative_to(REPO_ROOT)
    return files


def snippet_key(path: Path, root: Path) -> str:
    return path.relative_to(root).with_suffix("").as_posix()


def extract_snippet(path: Path, expected_language: str) -> str | None:
    raw = path.read_text(encoding="utf-8")
    matches = FENCE_RE.findall(raw)
    if len(matches) != 1:
        raise ValueError(f"{path.relative_to(REPO_ROOT)} must contain exactly one fenced {expected_language} snippet")

    language, code = matches[0]
    if language == "text" and UNSUPPORTED_SNIPPET_MARKER in code:
        return None
    if language != expected_language:
        raise ValueError(f"{path.relative_to(REPO_ROOT)} must use a {expected_language} code fence, got {language!r}")

    return code.strip()


def validate_schema_validation_examples() -> None:
    for root, language, violation_access, error_access in [
        (SNIPPET_ROOT, "kotlin", "result.constraintViolations", "result.errors"),
        (JAVA_SNIPPET_ROOT, "java", "result.getConstraintViolations()", "result.getErrors()"),
    ]:
        path = root / "events" / "appending" / "schema-validation.md"
        snippet = extract_snippet(path, language)
        if (snippet is None or violation_access not in snippet or "SchemaValidation" not in snippet
                or '"path"' not in snippet or error_access in snippet):
            raise ValueError(f"{path.relative_to(REPO_ROOT)} must show schema constraint violations and their path")


def split_imports(code: str) -> tuple[list[str], str]:
    imports: list[str] = []
    body: list[str] = []
    for line in code.splitlines():
        if line.startswith("import "):
            imports.append(line)
        else:
            body.append(line)
    return imports, "\n".join(body).strip()


def function_name(relative_path: str) -> str:
    return "snippet_" + re.sub(r"[^A-Za-z0-9_]", "_", relative_path)


def snippet_function(relative_path: str, body: str) -> str:
    prelude = textwrap.dedent(BODY_SNIPPETS[relative_path]).strip()
    lines = [line for line in [prelude, body] if line]
    function_body = textwrap.indent("\n\n".join(lines), "    ")
    return f"suspend fun {function_name(relative_path)}() {{\n{function_body}\n}}"


def generate_site_concepts_sources() -> dict[str, str]:
    """One Kotlin file per Concepts page, each in the page's own package."""
    pages: dict[str, tuple[set[str], list[str]]] = {}
    for path in snippet_files(SNIPPET_ROOT):
        relative_path = snippet_key(path, SNIPPET_ROOT)
        page = site_concepts_page(relative_path)
        if page is None:
            continue
        snippet = extract_snippet(path, "kotlin")
        if snippet is None:
            continue

        imports, parts = pages.setdefault(page, ({"import io.cratis.chronicle.IEventStore"}, []))
        snippet_imports, body = split_imports(snippet)
        imports.update(snippet_imports)
        parts.append(snippet_function(relative_path, body) if relative_path in BODY_SNIPPETS else body)

    return {
        page: "\n".join([
            '@file:Suppress("RedundantSuspendModifier", "UNUSED_VARIABLE", "UNUSED_PARAMETER", "unused")',
            "",
            f"package {SITE_CONCEPTS_KOTLIN_PACKAGE}.{page}",
            "",
            *sorted(imports),
            "",
            *parts,
            "",
        ])
        for page, (imports, parts) in pages.items()
    }


JAVA_TOP_LEVEL_TYPE_RE = re.compile(
    r"^(?:public\s+)?(?:final\s+|abstract\s+|sealed\s+)*(?:class|record|interface|enum)\s+(\w+)", re.M)


def split_java_top_level_types(code: str, location: str) -> list[tuple[str, str]]:
    """Split a snippet body into its top-level type declarations, each with its annotations.

    A Concepts snippet shows several public types together (for example a page's events), the
    way a reader sees them, while Java needs each public type in a file of its own. The client
    only discovers public artifact types, so the snippets must not drop to package-private to
    fit one file.
    """
    declarations: list[tuple[str, str]] = []
    pending: list[str] = []
    depth = 0
    for line in code.splitlines():
        if depth == 0 and not pending and not line.strip():
            continue
        pending.append(line)
        # Braces inside string and character literals do not change the nesting.
        structural = re.sub(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', "", line.split("//", 1)[0])
        depth += structural.count("{") - structural.count("}")
        if depth < 0:
            raise ValueError(f"{location}: unbalanced braces in Java snippet")
        if depth == 0 and "}" in structural:
            block = "\n".join(pending).strip()
            names = JAVA_TOP_LEVEL_TYPE_RE.findall(block)
            if len(names) != 1:
                raise ValueError(f"{location}: expected one top-level Java type per declaration, found {names}")
            declarations.append((names[0], block))
            pending = []
    if depth != 0 or any(line.strip() for line in pending):
        raise ValueError(f"{location}: Java snippet ends inside a declaration")
    return declarations


def generate_site_concepts_java_sources() -> dict[Path, str]:
    """One Java file per top-level type, in the page's own package."""
    sources: dict[Path, str] = {}
    for path in snippet_files(JAVA_SNIPPET_ROOT):
        relative_path = snippet_key(path, JAVA_SNIPPET_ROOT)
        page = site_concepts_page(relative_path)
        if page is None:
            continue
        code = extract_snippet(path, "java")
        if code is None:
            continue
        location = str(path.relative_to(REPO_ROOT))
        imports, body = split_imports(code)
        for name, declaration in split_java_top_level_types(body, location):
            generated = GENERATED_SITE_CONCEPTS_JAVA_ROOT / page / f"{name}.java"
            if generated in sources:
                raise ValueError(f"{location}: the {page} Concepts page declares the Java type {name} twice")
            sources[generated] = "\n".join(
                [f"package {SITE_CONCEPTS_JAVA_PACKAGE}.{page};", "", *imports, "", declaration, ""])
    return sources


def write_site_concepts_sources() -> None:
    # Generate every file in memory first, so a malformed snippet fails before anything is written.
    sources = {
        GENERATED_SITE_CONCEPTS_DIR / f"DocumentationSiteConcepts_{page}.kt": source
        for page, source in generate_site_concepts_sources().items()
    }
    sources.update(generate_site_concepts_java_sources())
    for path, source in sources.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(source, encoding="utf-8")


def remove_site_concepts_sources() -> None:
    # Remove by pattern rather than by a list of what was written, so a failure partway through
    # generation still leaves no generated source behind for a later :Testing build to compile.
    for path in GENERATED_SITE_CONCEPTS_DIR.glob("DocumentationSiteConcepts_*.kt"):
        path.unlink(missing_ok=True)
    shutil.rmtree(GENERATED_SITE_CONCEPTS_JAVA_ROOT, ignore_errors=True)


def client_snippet_packages(root: Path, language: str) -> dict[str, str]:
    keys = {snippet_key(path, root) for path in snippet_files(root)}
    grouped: dict[str, str] = {}
    for line in CLIENT_SNIPPET_GROUPS.read_text(encoding="utf-8").splitlines():
        if not line or line.startswith("#"):
            continue
        scope, *members = line.split()
        if scope not in {"both", "kotlin", "java"} or len(members) < 2:
            raise ValueError(f"Invalid client snippet group: {line}")
        if scope not in {"both", language}:
            continue
        for member in members:
            if member not in keys or member in grouped or site_concepts_page(member) is not None:
                raise ValueError(f"Invalid or repeated {language} client snippet group member: {member}")
            grouped[member] = members[0]

    # Encode separators rather than conflating paths such as a-b/c and a/b-c.
    def package_suffix(key: str) -> str:
        return "snippet_" + re.sub(r"[^A-Za-z0-9]", lambda match: f"_{ord(match[0]):x}_", key)

    return {key: package_suffix(grouped.get(key, key)) for key in keys}


def write_kotlin_sources() -> list[Path]:
    files = snippet_files(SNIPPET_ROOT)
    if not files:
        raise ValueError(f"No client snippets found in {SNIPPET_ROOT}")

    packages = client_snippet_packages(SNIPPET_ROOT, "kotlin")
    sources: dict[str, list[tuple[str, str]]] = {}
    for path in files:
        key = snippet_key(path, SNIPPET_ROOT)
        if site_concepts_page(key) is not None:
            continue
        snippet = extract_snippet(path, "kotlin")
        if snippet is not None:
            sources.setdefault(packages[key], []).append((key, snippet))

    GENERATED_KOTLIN_SOURCE_ROOT.mkdir(parents=True, exist_ok=True)
    written: list[Path] = []
    for package, snippets in sources.items():
        imports = {
            "import io.cratis.chronicle.ChronicleClient",
            "import io.cratis.chronicle.ChronicleOptions",
            "import io.cratis.chronicle.IEventStore",
        }
        declarations: list[str] = []
        functions: list[str] = []
        for key, snippet in snippets:
            snippet_imports, body = split_imports(snippet)
            imports.update(snippet_imports)
            if key == "read-models/getting-single-instance/basic":
                declarations.append('data class AccountInfo(val name: String = "", val balance: Double = 0.0)')
            if key in BODY_SNIPPETS:
                functions.append(snippet_function(key, body))
            else:
                declarations.append(body)

        source = "\n".join([
            '@file:Suppress("RedundantSuspendModifier", "UNUSED_VARIABLE", "UNUSED_PARAMETER")',
            "",
            f"package io.cratis.chronicle.documentation.kotlinclient.{package}",
            "",
            *sorted(imports),
            "",
            *declarations,
            "",
            *functions,
            "",
        ])
        path = GENERATED_KOTLIN_SOURCE_ROOT / f"{package}.kt"
        path.write_text(source, encoding="utf-8")
        written.append(path)
    return written


def java_snippet_file_name(path: Path) -> str:
    code = extract_snippet(path, "java")
    public_types = PUBLIC_TYPE_RE.findall(code or "")
    if len(public_types) > 1:
        raise ValueError(f"{path.relative_to(REPO_ROOT)} may declare at most one public Java type")
    if public_types:
        return public_types[0] + ".java"
    return "Snippet_" + re.sub(r"[^A-Za-z0-9_]", "_", snippet_key(path, JAVA_SNIPPET_ROOT)) + ".java"


def write_java_sources() -> list[Path]:
    files = snippet_files(JAVA_SNIPPET_ROOT)
    if not files:
        return []

    packages = client_snippet_packages(JAVA_SNIPPET_ROOT, "java")
    generated_names: dict[Path, Path] = {}
    sources: list[tuple[Path, str]] = []

    for path in files:
        key = snippet_key(path, JAVA_SNIPPET_ROOT)
        if site_concepts_page(key) is not None:
            continue
        code = extract_snippet(path, "java")
        if code is None:
            continue

        package = packages[key]
        target = GENERATED_JAVA_SOURCE_ROOT / package / java_snippet_file_name(path)
        if target in generated_names:
            raise ValueError(
                f"Java snippets {generated_names[target].relative_to(REPO_ROOT)} and "
                f"{path.relative_to(REPO_ROOT)} both generate {target.name} in {package}"
            )
        generated_names[target] = path
        sources.append((target, f"package io.cratis.chronicle.documentation.{package};\n\n{code}\n"))

    for generated_path, source in sources:
        generated_path.parent.mkdir(parents=True, exist_ok=True)
        generated_path.write_text(source, encoding="utf-8")

    return [generated_path for generated_path, _ in sources]


def page_files() -> list[Path]:
    return sorted(
        path
        for path in PAGE_ROOT.rglob("*.md")
        if not PAGE_EXCLUDED_DIRS & set(path.relative_to(PAGE_ROOT).parts)
    )


def page_snippets() -> list[dict]:
    """Every kotlin/java fence on a documentation page, with its directive."""
    snippets = []
    for path in page_files():
        lines = path.read_text(encoding="utf-8").splitlines()
        for index, line in enumerate(lines):
            match = PAGE_FENCE_RE.match(line)
            if not match:
                continue

            language = match.group(1)
            preceding = [text for text in lines[max(0, index - 3):index] if text.strip()]
            directives = [
                PAGE_DIRECTIVE_RE.search(text)
                for text in preceding
                if PAGE_DIRECTIVE_RE.search(text)
            ]
            location = f"{path.relative_to(REPO_ROOT)}:{index + 1}"
            if not directives:
                raise ValueError(
                    f"{location}: ```{language} fence has no '<!-- validate: ... -->' "
                    f"directive. Use skip, declarations, or body [needs=a,b]."
                )

            directive = directives[-1].group(1).split()
            mode = directive[0]
            if mode not in {"skip", "declarations", "body"}:
                raise ValueError(f"{location}: unknown validate mode {mode!r}")

            needs: list[str] = []
            for extra in directive[1:]:
                if not extra.startswith("needs="):
                    raise ValueError(f"{location}: unknown validate option {extra!r}")
                needs = [name for name in extra[len("needs="):].split(",") if name]
                for name in needs:
                    if name not in PAGE_PRELUDES[language]:
                        raise ValueError(f"{location}: unknown needs value {name!r}")

            closing = next(
                (offset for offset in range(index + 1, len(lines)) if lines[offset].startswith("```")),
                None,
            )
            if closing is None:
                raise ValueError(f"{location}: unterminated code fence")

            snippets.append({
                "location": location,
                "language": language,
                "mode": mode,
                "needs": needs,
                "code": "\n".join(lines[index + 1:closing]).strip(),
            })
    return snippets


def generate_page_kotlin(snippets: list[dict]) -> str:
    imports: set[str] = set()
    declarations: list[str] = []
    functions: list[str] = []

    for number, snippet in enumerate(snippets):
        if snippet["language"] != "kotlin" or snippet["mode"] == "skip":
            continue

        snippet_imports, body = split_imports(snippet["code"])
        imports.update(snippet_imports)
        if not body:
            continue

        if snippet["mode"] == "declarations":
            declarations.append(body)
        else:
            prelude = [PAGE_PRELUDES["kotlin"][name] for name in snippet["needs"]]
            block = textwrap.indent("\n".join([*prelude, body]), "    ")
            functions.append(f"suspend fun pageSnippet_{number}() {{\n{block}\n}}")

    return "\n".join([
        '@file:Suppress("RedundantSuspendModifier", "UNUSED_VARIABLE", "UNUSED_PARAMETER", "unused")',
        "",
        # Page snippets are a separate compilation group from the client snippets.
        f"package {PAGE_KOTLIN_PACKAGE}",
        "",
        *sorted(imports),
        "",
        *declarations,
        "",
        *functions,
        "",
    ])


PUBLIC_TYPE_RE = re.compile(r"^public\s+(?:final\s+)?(?:class|record|interface|enum)\s+(\w+)", re.M)


def write_page_java(snippets: list[dict]) -> list[Path]:
    GENERATED_PAGE_JAVA_ROOT.mkdir(parents=True, exist_ok=True)
    written: list[Path] = []

    # A tutorial page shows its imports once and the later fences build on
    # them, so pool every java import on the pages and give it to each
    # generated file — the same way the kotlin generator pools into one file.
    pooled_imports: set[str] = set()
    for snippet in snippets:
        if snippet["language"] == "java" and snippet["mode"] != "skip":
            pooled_imports.update(split_imports(snippet["code"])[0])

    for number, snippet in enumerate(snippets):
        if snippet["language"] != "java" or snippet["mode"] == "skip":
            continue

        body = split_imports(snippet["code"])[1]
        header = [f"package {PAGE_JAVA_PACKAGE};", "", *sorted(pooled_imports), ""]

        if snippet["mode"] == "declarations":
            public_types = PUBLIC_TYPE_RE.findall(body)
            if len(public_types) > 1:
                raise ValueError(
                    f"{snippet['location']}: a java snippet may declare at most one "
                    f"public top-level type, found {public_types}"
                )
            name = public_types[0] if public_types else f"PageSnippet_{number}"
            source = "\n".join([*header, body, ""])
        else:
            prelude = [PAGE_PRELUDES["java"][need] for need in snippet["needs"]]
            name = f"PageSnippet_{number}"
            block = textwrap.indent("\n".join([*prelude, body]), "        ")
            source = "\n".join([
                *header,
                f"class {name} {{",
                "    @SuppressWarnings(\"unused\")",
                "    void run() throws Exception {",
                block,
                "    }",
                "}",
                "",
            ])

        generated = GENERATED_PAGE_JAVA_ROOT / f"{name}.java"
        generated.write_text(source, encoding="utf-8")
        written.append(generated)

    return written


def gradle_command() -> list[str]:
    gradlew = REPO_ROOT / "gradlew"
    executable = str(gradlew) if gradlew.exists() else "gradle"
    return [executable, ":Testing:compileTestKotlin", ":Testing:compileTestJava", "--rerun", "--no-configuration-cache"]


def main() -> int:
    # Parse everything before writing anything, so a malformed directive fails
    # without leaving generated sources behind in the tree.
    snippets = page_snippets()
    validate_schema_validation_examples()
    checked = sum(1 for snippet in snippets if snippet["mode"] != "skip")
    print(f"Compiling {checked} documentation page snippets ({len(snippets) - checked} skipped).")

    generated_kotlin_sources: list[Path] = []
    generated_java_sources: list[Path] = []
    generated_page_java_sources: list[Path] = []
    GENERATED_PAGE_SOURCE.parent.mkdir(parents=True, exist_ok=True)

    try:
        generated_kotlin_sources = write_kotlin_sources()
        generated_java_sources = write_java_sources()
        write_site_concepts_sources()
        GENERATED_PAGE_SOURCE.write_text(generate_page_kotlin(snippets), encoding="utf-8")
        generated_page_java_sources = write_page_java(snippets)

        subprocess.run(gradle_command(), cwd=REPO_ROOT, check=True)
    finally:
        GENERATED_PAGE_SOURCE.unlink(missing_ok=True)
        for source in generated_kotlin_sources + generated_java_sources + generated_page_java_sources:
            source.unlink(missing_ok=True)
        remove_site_concepts_sources()
        for directory in {source.parent for source in generated_java_sources + generated_kotlin_sources}:
            try:
                directory.rmdir()
            except OSError:
                pass  # Leave unrelated files in generated-source directories alone.

        gradle_dirs = [
            GENERATED_PAGE_JAVA_ROOT,
            GENERATED_JAVA_SOURCE_ROOT,
            REPO_ROOT / "Testing" / "src" / "test" / "java" / "io" / "cratis" / "chronicle",
            REPO_ROOT / "Testing" / "src" / "test" / "java" / "io" / "cratis",
            REPO_ROOT / "Testing" / "src" / "test" / "java" / "io",
            REPO_ROOT / "Testing" / "src" / "test" / "java",
            REPO_ROOT / "Testing" / "src" / "test" / "kotlin",
            REPO_ROOT / "Testing" / "src" / "test",
            REPO_ROOT / "Testing" / "src",
        ]
        for directory in gradle_dirs:
            try:
                directory.rmdir()
            except OSError:
                break

    print("Kotlin Chronicle client snippets compiled successfully.")
    print("Documentation page snippets compiled successfully.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as error:
        print(f"Client snippet validation failed: {error}", file=sys.stderr)
        raise SystemExit(1)
