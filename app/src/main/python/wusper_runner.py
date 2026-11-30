import importlib
import io
import os
import runpy
import shlex
import sys
import traceback
from contextlib import redirect_stdout, redirect_stderr


def _evict_workspace_modules(workspace_dir: str) -> None:
    """Evicts cached modules loaded from workspace_dir so edits take effect immediately."""
    if not workspace_dir:
        return
    ws_real = os.path.realpath(workspace_dir)
    to_remove = []
    for name, mod in list(sys.modules.items()):
        mod_file = getattr(mod, "__file__", None)
        if mod_file:
            try:
                if os.path.realpath(mod_file).startswith(ws_real):
                    to_remove.append(name)
            except Exception:
                pass
    for name in to_remove:
        sys.modules.pop(name, None)
    importlib.invalidate_caches()


def _strip_shell_redirections(tokens: list) -> list:
    """Strips harmless shell redirection tokens like 2>&1 or 1>&2 if the AI included them."""
    cleaned = []
    for tok in tokens:
        if tok in ("2>&1", "1>&2", ">&2", "&>"):
            continue
        cleaned.append(tok)
    return cleaned


def run_python_command(raw_args: str, workspace_dir: str, extra_env: dict = None) -> tuple:
    """
    Executes a python3 CLI-style invocation (e.g. '-c "..."', '-m unittest', 'script.py arg1')
    inside workspace_dir using Wusper Code's embedded CPython 3.11 runtime.
    Always returns (int exit_code, str combined_output) — never a Python bool!
    """
    stdout_buf = io.StringIO()
    stderr_buf = io.StringIO()
    old_cwd = os.getcwd()
    old_argv = list(sys.argv)
    old_path = list(sys.path)
    exit_code = 0
    old_env = {}
    if extra_env:
        for k, v in dict(extra_env).items():
            old_env[k] = os.environ.get(k)
            os.environ[str(k)] = str(v)

    try:
        if workspace_dir and os.path.isdir(workspace_dir):
            os.chdir(workspace_dir)
            if workspace_dir not in sys.path:
                sys.path.insert(0, workspace_dir)
            _evict_workspace_modules(workspace_dir)

        tokens = _strip_shell_redirections(shlex.split(raw_args) if raw_args.strip() else [])
        if not tokens or tokens[0] in ("-V", "--version"):
            return 0, f"Python {sys.version}"

        with redirect_stdout(stdout_buf), redirect_stderr(stderr_buf):
            if tokens[0] == "-c":
                code = tokens[1] if len(tokens) > 1 else ""
                sys.argv = ["-c"] + tokens[2:]
                ns = {"__name__": "__main__", "__file__": "<string>"}
                exec(compile(code, "<string>", "exec"), ns, ns)
            elif tokens[0] == "-m":
                if len(tokens) < 2:
                    stderr_buf.write("Argument expected for the -m option\n")
                    exit_code = 2
                else:
                    mod = tokens[1]
                    sys.argv = [mod] + tokens[2:]
                    runpy.run_module(mod, run_name="__main__", alter_sys=True)
            else:
                script_path = tokens[0]
                if not os.path.isabs(script_path):
                    script_path = os.path.join(workspace_dir, script_path)
                if not os.path.exists(script_path):
                    stderr_buf.write(f"python3: can't open file '{tokens[0]}': No such file or directory\n")
                    exit_code = 2
                else:
                    sys.argv = [script_path] + tokens[1:]
                    runpy.run_path(script_path, run_name="__main__")
    except SystemExit as e:
        if e.code is None:
            exit_code = 0
        elif isinstance(e.code, bool):
            # Must check bool BEFORE int in Python (bool is a subclass of int; Chaquopy rejects bool->Int!)
            exit_code = 1 if e.code else 0
        elif isinstance(e.code, int):
            exit_code = int(e.code)
        else:
            stderr_buf.write(str(e.code) + "\n")
            exit_code = 1
    except Exception:
        exit_code = 1
        stderr_buf.write(traceback.format_exc())
    finally:
        sys.argv = old_argv
        sys.path = old_path
        for k, prev in old_env.items():
            if prev is None:
                os.environ.pop(k, None)
            else:
                os.environ[k] = prev
        try:
            os.chdir(old_cwd)
        except Exception:
            pass

    out = stdout_buf.getvalue()
    err = stderr_buf.getvalue()
    combined = out + (("\n" if out and err else "") + err if err else "")
    return int(exit_code), str(combined or "(no output)")
