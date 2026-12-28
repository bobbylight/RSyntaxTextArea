#!/usr/bin/env bash
#
# Profiles RSyntaxTextArea versions on JDK versions in a real window, and writes
# a side-by-side markdown report.  macOS only (java_home, caffeinate).
#
# Usage:
#   profile.sh --out DIR --jdk 25 [--jdk 21 ...] --rsta SPEC [--rsta SPEC ...] [--quick]
#
# SPEC is one of:
#   4.0.2              a released version (Gradle cache, ~/.m2, or Maven Central)
#   master, a1b2c3d    a git ref, built from a temporary worktree
#   dir:/path          an existing checkout, built as it is (uncommitted changes included)
# A spec may be given a label with LABEL=SPEC, e.g. "pr818=dir:/path".
#
# --line-height LABEL=N: profile that spec with its line height multiplier set
# to N, e.g. "--line-height master_lh14=1.4".  Needs RSTA with #160.
# --quick: 3 runs and a 2 s budget per scenario, to check that everything works.
set -euo pipefail

SKILL_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO="$(git -C "$SKILL_DIR" rev-parse --show-toplevel)"
OUT=""
JDKS=()
SPECS=()
LINE_HEIGHTS=()
RUNS=20
BUDGET_MS=8000

while [[ $# -gt 0 ]]; do
	case "$1" in
		--out) OUT="$2"; shift 2 ;;
		--jdk) JDKS+=("$2"); shift 2 ;;
		--rsta) SPECS+=("$2"); shift 2 ;;
		--line-height) LINE_HEIGHTS+=("$2"); shift 2 ;;
		--quick) RUNS=3; BUDGET_MS=2000; shift ;;
		*) echo "Unknown argument: $1" >&2; exit 2 ;;
	esac
done
if [[ -z "$OUT" || ${#JDKS[@]} -eq 0 || ${#SPECS[@]} -eq 0 ]]; then
	echo "Usage: profile.sh --out DIR --jdk N [--jdk N] --rsta SPEC [--rsta SPEC] [--quick]" >&2
	exit 2
fi
mkdir -p "$OUT/jars" "$OUT/classes" "$OUT/results" "$OUT/logs"

# JDK 25 builds RSTA from source and compiles the benchmark
BUILD_JAVA_HOME="$(/usr/libexec/java_home -v 25+ 2>/dev/null)" || { echo "JDK 25+ not found" >&2; exit 1; }

resolve_jdk() {
	/usr/libexec/java_home -v "$1" 2>/dev/null || { echo "JDK $1 not found" >&2; exit 1; }
}

build_dir() { # $1 = checkout dir, $2 = destination jar
	(cd "$1" && JAVA_HOME="$BUILD_JAVA_HOME" ./gradlew -q :RSyntaxTextArea:jar >/dev/null)
	local jar
	jar="$(ls "$1"/RSyntaxTextArea/build/libs/rsyntaxtextarea-*.jar | grep -vE -- '-(sources|javadoc)\.jar$' | head -1)"
	cp "$jar" "$2"
}

resolve_rsta() { # $1 = spec, $2 = destination jar
	local spec="$1" dest="$2"
	if [[ "$spec" == dir:* ]]; then
		build_dir "${spec#dir:}" "$dest"
	elif [[ "$spec" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
		local found
		found="$(find ~/.gradle/caches/modules-2/files-2.1/com.fifesoft/rsyntaxtextarea/"$spec" \
			~/.m2/repository/com/fifesoft/rsyntaxtextarea/"$spec" \
			-name "rsyntaxtextarea-$spec.jar" 2>/dev/null | head -1 || true)"
		if [[ -n "$found" ]]; then
			cp "$found" "$dest"
		else
			curl -fsSL -o "$dest" \
				"https://repo1.maven.org/maven2/com/fifesoft/rsyntaxtextarea/$spec/rsyntaxtextarea-$spec.jar"
		fi
	else
		local wt
		wt="$(mktemp -d "$OUT/build-XXXXXX")"
		git -C "$REPO" worktree add -q --detach "$wt" "$spec"
		build_dir "$wt" "$dest"
		git -C "$REPO" worktree remove --force "$wt"
	fi
}

# A Java corpus for the 100K-line scenarios: this repo's own sources, as of a
# fixed release so results can be compared between runs.  Changing it changes
# the results, some of them a lot
CORPUS_REF=4.1.0
CORPUS="$OUT/corpus.java"
git -C "$REPO" rev-parse --quiet --verify "$CORPUS_REF^{commit}" > /dev/null || {
	echo "The benchmark's text comes from the $CORPUS_REF tag. Fetch it with: git fetch --tags" >&2
	exit 1
}
mkdir -p "$OUT/corpus-src"
git -C "$REPO" archive "$CORPUS_REF" RSyntaxTextArea/src/main/java | tar -x -C "$OUT/corpus-src"
find "$OUT/corpus-src" -name '*.java' | LC_ALL=C sort | tr '\n' '\0' | xargs -0 cat > "$CORPUS"

LABELS=()
for entry in "${SPECS[@]}"; do
	label="${entry%%=*}"
	spec="${entry#*=}"
	[[ "$entry" == *=* ]] || { label="$entry"; spec="$entry"; }
	label="$(echo "$label" | tr -c 'A-Za-z0-9._\n-' '_')"
	echo "Resolving RSTA $label ($spec)..."
	resolve_rsta "$spec" "$OUT/jars/$label.jar"
	mkdir -p "$OUT/classes/$label"
	"$BUILD_JAVA_HOME/bin/javac" --release 11 -nowarn -d "$OUT/classes/$label" \
		-cp "$OUT/jars/$label.jar" "$SKILL_DIR/ProfileBench.java"
	LABELS+=("$label")
done

for jdk in "${JDKS[@]}"; do
	java_home="$(resolve_jdk "$jdk")"
	for label in "${LABELS[@]}"; do
		name="jdk${jdk}_$label"
		line_height_arg=()
		for lh in ${LINE_HEIGHTS[@]+"${LINE_HEIGHTS[@]}"}; do
			[[ "${lh%%=*}" == "$label" ]] && line_height_arg=("-Dbench.lineHeight=${lh#*=}")
		done
		echo "Profiling RSTA $label on JDK $jdk (a window will open; don't touch it)..."
		caffeinate -dimsu "$java_home/bin/java" -Dbench.label="$label" -Dbench.runs="$RUNS" \
			${line_height_arg[@]+"${line_height_arg[@]}"} \
			-Dbench.budgetMs="$BUDGET_MS" -cp "$OUT/classes/$label:$OUT/jars/$label.jar" \
			ProfileBench "$CORPUS" > "$OUT/results/$name.tsv" 2> "$OUT/logs/$name.log" || {
			echo "  FAILED; see $OUT/logs/$name.log" >&2
		}
	done
done

python3 -I "$SKILL_DIR/merge_results.py" "$OUT"/results/*.tsv > "$OUT/report.md"
echo "Report: $OUT/report.md"
