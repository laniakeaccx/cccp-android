#!/usr/bin/env python3
"""Makes Dear ImGui's OpenGL backend use the GL functions glad has already loaded. Idempotent.

ImGui's own loader (imgl3w) looks for libGL.so.1/libGLX/libOpenGL through dlopen. Where OpenGL comes from another library
(MobileGlues, loaded by SDL under its own name) it finds nothing and the game stops with
"Failed to initialize OpenGL loader!". The game loads GL through glad + SDL_GL_GetProcAddress anyway.
Usage: imgui-use-glad.py <cccp checkout>
"""
import pathlib, sys

p = pathlib.Path(sys.argv[1]) / "Source/GUI/imgui/backends/imgui_impl_opengl3.cpp"
t = p.read_text()
MARK = "CCCP-GLAD"
if MARK in t:
    print("imgui already uses glad")
    sys.exit(0)
old = "// GL includes\n#if defined(IMGUI_IMPL_OPENGL_ES2)\n"
assert t.count(old) == 1, "imgui_impl_opengl3.cpp layout changed"
new = ("// GL includes\n"
       "// CCCP-GLAD: the functions come from glad, loaded through SDL by WindowMan, not from ImGui's own loader.\n"
       "#define IMGUI_IMPL_OPENGL_LOADER_CUSTOM\n"
       "#include \"glad/gl.h\"\n"
       "#if defined(IMGUI_IMPL_OPENGL_ES2)\n")
p.write_text(t.replace(old, new))
print("imgui now uses glad")
