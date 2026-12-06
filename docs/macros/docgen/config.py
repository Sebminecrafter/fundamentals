import json
import yaml
from pathlib import Path

class ConfigLookupError(ValueError):
    pass

def load_config():
    root = Path(__file__).resolve().parents[3]
    config_path = root / "src" / "main" / "resources" / "config.yml"
    with config_path.open("r", encoding="utf-8") as config_file:
        return yaml.safe_load(config_file)

def format_value(value):
    if isinstance(value, str):
        return f'`"{value}"`' if "\n" in value or " " in value else f"`{value}`"
    if isinstance(value, bool):
        return f"`{str(value).lower()}`"
    if isinstance(value, list):
        return "`" + ", ".join(str(item) for item in value) + "`"
    if value is None:
        return "`null`"
    return f"`{value}`"

def format_raw(value):
    if isinstance(value, str):
        return json.dumps(value, ensure_ascii=False)
    if isinstance(value, bool):
        return str(value).lower()
    if isinstance(value, list):
        return json.dumps(value, ensure_ascii=False)
    if value is None:
        return "null"
    return str(value)

def lookup(config, key):
    current = config
    for segment in key.split("."):
        if not isinstance(current, dict) or segment not in current:
            raise ConfigLookupError(f"Config key not found: {key}")
        current = current[segment]
    return current

def yaml_scalar(value):
    if isinstance(value, str):
        return json.dumps(value, ensure_ascii=False)
    return yaml.safe_dump(
        value,
        allow_unicode=True,
        default_flow_style=True,
        sort_keys=False,
        width=1000000000,
    ).splitlines()[0]

def yaml_key(value):
    return yaml.safe_dump(
        str(value),
        allow_unicode=True,
        default_flow_style=True,
        sort_keys=False,
        width=1000000000,
    ).splitlines()[0]

def render_yaml_value(value, indent, depth, max_depth):
    prefix = " " * indent

    if isinstance(value, dict):
        if not value:
            return [prefix + "{}"]
        if depth >= max_depth:
            return [prefix + "# ..."]

        lines = []
        for key, child in value.items():
            lines.extend(render_yaml_entry(key, child, indent, depth + 1, max_depth))
        return lines

    if isinstance(value, list):
        if not value:
            return [prefix + "[]"]
        if depth >= max_depth:
            return [prefix + "# ..."]

        lines = []
        for item in value:
            if isinstance(item, (dict, list)) and item:
                lines.append(prefix + "-")
                lines.extend(render_yaml_value(item, indent + 2, depth + 1, max_depth))
            else:
                lines.append(prefix + "- " + yaml_scalar(item))
        return lines

    return [prefix + yaml_scalar(value)]

def render_yaml_entry(key, value, indent, depth, max_depth):
    prefix = " " * indent
    rendered_key = yaml_key(key)

    if isinstance(value, (dict, list)) and value:
        return [f"{prefix}{rendered_key}:"] + render_yaml_value(
            value, indent + 2, depth, max_depth
        )

    return [f"{prefix}{rendered_key}: {yaml_scalar(value)}"]

def render_config_snippet(config, key, max_depth, max_length):
    """Render a dotted subtree with relative depth and a YAML body-line limit."""
    if not isinstance(key, str) or not key or any(not part for part in key.split(".")):
        raise ValueError("Config key must be a non-empty dotted key")
    if isinstance(max_depth, bool) or not isinstance(max_depth, int) or max_depth < 0:
        raise ValueError("Maximum depth must be a non-negative integer")
    if isinstance(max_length, bool) or not isinstance(max_length, int) or max_length < 1:
        raise ValueError("Maximum length must be a positive integer")

    value = lookup(config, key)
    segments = key.split(".")
    lines = [
        f'{" " * (index * 2)}{yaml_key(segment)}:'
        for index, segment in enumerate(segments[:-1])
    ]
    lines.extend(
        render_yaml_entry(
            segments[-1],
            value,
            indent=(len(segments) - 1) * 2,
            depth=0,
            max_depth=max_depth,
        )
    )

    if len(lines) > max_length:
        omitted_indent = (
            len(lines[max_length - 1]) - len(lines[max_length - 1].lstrip())
            if max_length > 1
            else 0
        )
        lines = lines[:max_length - 1] + [
            " " * omitted_indent + f"# ..."
        ]

    return "```yaml\n" + "\n".join(lines) + "\n```"

def register(env):
    config = load_config()

    @env.macro
    def config_value(key):
        return format_value(lookup(config, key))

    @env.macro
    def config_value_raw(key):
        return format_raw(lookup(config, key))

    @env.macro
    def config_snippet(key, max_depth, max_length):
        return render_config_snippet(config, key, max_depth, max_length)
