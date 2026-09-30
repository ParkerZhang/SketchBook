#!/usr/bin/env sh
set -eu

if [ "$#" -gt 1 ]; then
    echo "Usage: $0 [output-file]" >&2
    exit 2
fi

output=${1:-sample-article.txt}

cat > "$output" <<'ARTICLE'
Ada Lovelace was a mathematician who worked with Charles Babbage on ideas for
the Analytical Engine. Babbage designed the Analytical Engine, an early
mechanical general-purpose computer. Lovelace wrote notes describing how the
machine could follow a sequence of instructions to calculate Bernoulli numbers.
ARTICLE

printf 'Created sample article: %s\n' "$output"
