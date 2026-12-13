# SHAva (.shava) Syntax

Syntax highlighting for the SHAva template language (`.shava` files), matching
the current C-style dialect:

- `#div(class: 'card') { ... }` tags with attribute pairs, and void tags like `#hr();`
- `yield`, `if / elif / else`, `for`, `while`, `fn`, `return`
- `str`, `int`, `double`, `bool`, `void` type keywords and `true` / `false`
- postfix conversions: `.to_str()`, `.to_int()`, `.to_double()`
- `//` line comments, single- and double-quoted strings with escapes

Install the `.vsix` from this folder with `code --install-extension shava-syntax-0.2.0.vsix`.
