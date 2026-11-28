import io
import os
import runpy
import shlex
import sys
import traceback
from contextlib import redirect_stdout, redirect_stderr


def run_python_command(raw_args: str, workspace_dir: str) -> tuple:
    """
    Executes a python3 CLI-style invocation (e.g. '-c "..."', 'script.py arg1', '--version')
    inside the given workspace_dir using Wusper Code's embedded CPython 3.11 runtime.
    Returns (exit_code: int, combined_output: str).
    """
    stdout_buf = io.StringIO()
    stderr_buf = io.StringIO()
    old_cwd = os.getcwd()
    old_argv = list(sys.argv)
    old_path = list(sys.path)
    exit_code = 0

    try:
        if workspace_dir and os.path.isdir(workspace_dir):
            os.chdir(workspace_dir)
            if workspace_dir not in sys.path:
                sys.path.insert(0, workspace_dir)

        tokens = shlex.split(raw_args) if raw_args.strip() else []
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
        elif isinstance(e.code, int):
            exit_code = e.code
        else:
            stderr_buf.write(str(e.code) + "\n")
            exit_code = 1
    except Exception:
        exit_code = 1
        stderr_buf.write(traceback.format_exc())
    finally:
        sys.argv = old_argv
        sys.path = old_path
        try:
            os.chdir(old_cwd)
        except Exception:
            pass

    out = stdout_buf.getvalue()
    err = stderr_buf.getvalue()
    combined = out + (("\n" if out and err else "") + err if err else "")
    return exit_code, combined or "(no output)"
