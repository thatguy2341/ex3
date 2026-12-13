#!/usr/bin/env python3
# ex3 MEGA test: one big realistic L program + many one-edit mutants + extra edge cases.
# Runs SEMANT exactly like self-check.py (cwd = ex3, 10 s timeout, byte-for-byte compare).
#
#   python3 ex3_mega.py ../ex3            run everything
#   python3 ex3_mega.py ../ex3 -k MUT     only cases whose name contains MUT
#   python3 ex3_mega.py ../ex3 -v         print the program of every failing case
#   python3 ex3_mega.py ../ex3 --dump DIR write all cases as DIR/NAME.txt + NAME_Expected_Output.txt
#
# A line ending with @@ is the line of the FIRST error -> expected ERROR(that line); no @@ -> OK.
import os, re, sys, subprocess, tempfile, argparse

# ---------------------------------------------------------------------------
# PART A: the base program. Uses almost every feature of L. Must give OK.
# ---------------------------------------------------------------------------
BASE = r"""
array IntArray = int[];
array StrArray = string[];
array Matrix = IntArray[];

int MAX := 100;
string greeting := "hello";

int abs(int x) {
  if (x < 0) { return 0 - x; }
  return x;
}

int max2(int a, int b) {
  if (a > b) { return a; } else { return b; }
}

class Shape {
  int id;
  string name := "shape";
  int area() { return 0; }
  int bigger(Shape other) {
    if (other = nil) { return 1; }
    return area() > other.area();
  }
  string describe() { return name; }
}

class Rect extends Shape {
  int w;
  int h;
  int area() { return w * h; }
  void resize(int nw, int nh) { w := nw; h := nh; }
}

class Square extends Rect {
  int side() { return w; }
  int area() { return side() * side(); }
}

class Circle extends Shape {
  int r;
  int area() { return 3 * r * r; }
}

array Shapes = Shape[];

class Node {
  int value;
  Node next;
  Node append(int v) {
    Node n := new Node;
    n.value := v;
    n.next := nil;
    next := n;
    return n;
  }
  int len() {
    if (next = nil) { return 1; }
    return 1 + next.len();
  }
}

class List {
  Node head;
  int size;
  void push(int v) {
    Node n := new Node;
    n.value := v;
    n.next := head;
    head := n;
    size := size + 1;
  }
  int sum() {
    int s := 0;
    Node cur := head;
    while (1 - (cur = nil)) {
      s := s + cur.value;
      cur := cur.next;
    }
    return s;
  }
  int contains(int v) {
    Node p := head;
    while (1 - (nil = p)) {
      if (p.value = v) { return 1; }
      p := p.next;
    }
    return 0;
  }
}

class Stack {
  IntArray data;
  int top;
  void init(int cap) {
    data := new int[cap];
    top := 0;
  }
  void push(int v) {
    data[top] := v;
    top := top + 1;
  }
  int pop() {
    top := top - 1;
    return data[top];
  }
  int isEmpty() { return top = 0; }
}

int totalArea(Shapes arr, int n) {
  int i := 0;
  int total := 0;
  while (i < n) {
    if (1 - (arr[i] = nil)) {
      total := total + arr[i].area();
    }
    i := i + 1;
  }
  return total;
}

Matrix identity(int n) {
  Matrix m := new IntArray[n];
  int i := 0;
  while (i < n) {
    m[i] := new int[n];
    int j := 0;
    while (j < n) {
      if (i = j) { m[i][j] := 1; } else { m[i][j] := 0; }
      j := j + 1;
    }
    i := i + 1;
  }
  return m;
}

string repeat(string s, int k) {
  string out := "";
  while (k > 0) {
    out := out + s;
    k := k - 1;
  }
  return out;
}

void main() {
  Shapes arr := new Shape[4];
  Rect r := new Rect;
  r.resize(3, 4);
  Square sq := new Square;
  sq.resize(5, 5);
  Circle c := new Circle;
  c.r := 2;
  arr[0] := r;
  arr[1] := sq;
  arr[2] := c;
  arr[3] := nil;
  PrintInt(totalArea(arr, 4));
  PrintInt(r.bigger(sq));
  PrintString(sq.describe());

  List l := new List;
  l.push(5);
  l.push(abs(-7));
  PrintInt(l.sum() + l.contains(5));

  Stack st := new Stack;
  st.init(MAX);
  st.push(max2(1, 2));
  if (st.isEmpty() = 0) { PrintInt(st.pop()); }

  Matrix m := identity(3);
  PrintInt(m[1][1] + m[0][2]);

  StrArray words := new string[2];
  words[0] := greeting;
  words[1] := repeat("ab", 3);
  PrintString(words[0] + words[1]);

  Shape s := sq;
  Rect back := sq;
  int same := s = back;
  int none := s = nil;
  PrintInt(same + none);
}
""".strip("\n").split("\n")

# ---------------------------------------------------------------------------
# PART B: mutants of BASE. Each edit finds the ONE base line that contains
# `anchor` and:  R = replaces it, A = inserts a line after it, B = inserts before it,
#                M = keeps it but marks it as the expected error line.
# Put @@ at the end of the line that must be reported. No @@ anywhere -> OK.
# ---------------------------------------------------------------------------
MUTANTS = [
 # --- globals / functions
 ("MUT_01_unknown_type_global",        [("R", "int MAX := 100;", "Integer MAX := 100;@@")]),
 ("MUT_02_global_init_wrong_type",     [("R", "int MAX := 100;", 'int MAX := "hundred";@@')]),
 ("MUT_03_duplicate_global",           [("A", 'string greeting := "hello";', "int greeting;@@")]),
 ("MUT_04_return_string_from_int",     [("R", "if (x < 0) { return 0 - x; }", '  if (x < 0) { return "neg"; }@@')]),
 ("MUT_05_return_nothing_from_int",    [("R", "  return x;", "  return;@@")]),
 ("MUT_06_string_condition",           [("R", "if (a > b) {", '  if ("a") { return a; } else { return b; }@@')]),
 ("MUT_07_bad_return_in_else",         [("R", "if (a > b) {", '  if (a > b) { return a; } else { return "b"; }@@')]),
 ("MUT_08_call_function_defined_later",[("A", "int max2(int a, int b) {", '  PrintString(repeat("x", 1));@@')]),
 ("MUT_09_class_used_before_defined",  [("A", "int abs(int x) {", "  List tmp := nil;@@")]),
 ("MUT_10_redefine_PrintInt",          [("A", 'string greeting := "hello";', "void PrintInt(int x) { return; }@@")]),
 # --- class Shape
 ("MUT_11_field_init_wrong_type",      [("R", 'string name := "shape";', "  string name := 5;@@")]),
 ("MUT_12_compare_class_with_int",     [("R", "if (other = nil)", "    if (other = 5) { return 1; }@@")]),
 ("MUT_13_call_missing_method",        [("R", "return area() > other.area();", "    return area() > other.perimeter();@@")]),
 ("MUT_14_method_used_before_defined", [("A", "int bigger(Shape other) {", "    string d := describe();@@")]),
 # --- inheritance
 ("MUT_15_override_other_return",      [("R", "int area() { return w * h; }", '  string area() { return "x"; }@@')]),
 ("MUT_16_override_extra_param",       [("R", "int area() { return side() * side(); }", "  int area(int k) { return k; }@@")]),
 ("MUT_17_field_shadows_inherited",    [("A", "class Square extends Rect {", "  int w;@@")]),
 ("MUT_18_sibling_field_not_visible",  [("R", "int area() { return 3 * r * r; }", "  int area() { return w * r; }@@")]),
 ("MUT_19_extends_undefined",          [("R", "class Circle extends Shape {", "class Circle extends Oval {@@")]),
 ("MUT_20_field_shadows_inherited_method", [("A", "  int r;", "  int area;@@")]),
 ("MUT_21_duplicate_method",           [("A", "int side() { return w; }", "  int side() { return h; }@@")]),
 ("MUT_22_void_method_returns_value",  [("R", "void resize(int nw, int nh)", "  void resize(int nw, int nh) { w := nw; return h; }@@")]),
 ("MUT_23_div_by_zero_literal",        [("R", "int area() { return 3 * r * r; }", "  int area() { return 3 * r / 0; }@@")]),
 ("MUT_24_array_of_undefined_class",   [("R", "array Shapes = Shape[];", "array Shapes = Polygon[];@@")]),
 # --- Node / List
 ("MUT_25_int_into_class_field",       [("R", "    next := n;", "    next := v;@@")]),
 ("MUT_26_int_instead_of_nil",         [("R", "    n.next := nil;", "    n.next := 0;@@")]),
 ("MUT_27_int_plus_string",            [("R", "size := size + 1;", '    size := size + "one";@@')]),
 ("MUT_28_class_as_condition",         [("R", "while (1 - (cur = nil)) {", "    while (cur) {@@")]),
 ("MUT_29_int_eq_string",              [("R", "if (p.value = v)", '      if (p.value = "v") { return 1; }@@')]),
 ("MUT_30_redeclare_local",            [("A", "    int s := 0;", '    string s := "dup";@@')]),
 ("MUT_31_shadow_changes_later_lookup",[("A", "    int s := 0;", '    string head := "shadow";'),
                                        ("M", "    Node cur := head;", None)]),
 # --- Stack
 ("MUT_32_new_string_into_int_array",  [("R", "data := new int[cap];", "    data := new string[cap];@@")]),
 ("MUT_33_new_size_zero",              [("R", "data := new int[cap];", "    data := new int[0];@@")]),
 ("MUT_34_negative_subscript",         [("R", "data[top] := v;", "    data[-1] := v;@@")]),
 ("MUT_35_return_array_as_int",        [("R", "return data[top];", "    return data;@@")]),
 ("MUT_36_int_eq_nil",                 [("R", "int isEmpty() { return top = 0; }", "  int isEmpty() { return top = nil; }@@")]),
 # --- totalArea / identity / repeat
 ("MUT_37_int_plus_string_result",     [("R", "total := total + arr[i].area();", "      total := total + arr[i].describe();@@")]),
 ("MUT_38_class_eq_int",               [("R", "if (1 - (arr[i] = nil)) {", "    if (1 - (arr[i] = 0)) {@@")]),
 ("MUT_39_new_wrong_element_level",    [("R", "Matrix m := new IntArray[n];", "  Matrix m := new int[n];@@")]),
 ("MUT_40_row_gets_wrong_new",         [("R", "m[i] := new int[n];", "    m[i] := new IntArray[n];@@")]),
 ("MUT_41_string_local_gets_int",      [("R", "int j := 0;", "    string j := 0;@@")]),
 ("MUT_42_row_gets_int",               [("R", "if (i = j) {", "      if (i = j) { m[i][j] := 1; } else { m[i] := 0; }@@")]),
 ("MUT_43_return_row_not_matrix",      [("R", "  return m;", "  return m[0];@@")]),
 ("MUT_44_block_var_out_of_scope",     [("B", "  return m;", "  PrintInt(j);@@")]),
 ("MUT_45_string_gets_nil",            [("R", 'string out := "";', "  string out := nil;@@")]),
 ("MUT_46_string_plus_int",            [("R", "out := out + s;", "    out := out + k;@@")]),
 ("MUT_47_string_minus_int",           [("R", "k := k - 1;", "    k := s - 1;@@")]),
 ("MUT_48_string_gt_string",           [("R", "while (k > 0) {", '  while (s > "a") {@@')]),
 # --- main
 ("MUT_49_new_son_array_into_father_array", [("R", "Shapes arr := new Shape[4];", "  Shapes arr := new Rect[4];@@")]),
 ("MUT_50_too_few_args",               [("R", "r.resize(3, 4);", "  r.resize(3);@@")]),
 ("MUT_51_wrong_arg_type_inherited",   [("R", "sq.resize(5, 5);", '  sq.resize(5, "five");@@')]),
 ("MUT_52_field_of_other_class",       [("R", "c.r := 2;", "  c.w := 2;@@")]),
 ("MUT_53_int_into_class_array",       [("R", "arr[3] := nil;", "  arr[3] := 7;@@")]),
 ("MUT_54_PrintString_of_int",         [("R", "PrintInt(totalArea(arr, 4));", "  PrintString(totalArea(arr, 4));@@")]),
 ("MUT_55_array_to_class_param",       [("R", "PrintInt(r.bigger(sq));", "  PrintInt(sq.bigger(arr));@@")]),
 ("MUT_56_void_call_as_argument",      [("R", "PrintInt(r.bigger(sq));", "  PrintInt(r.resize(1, 2));@@")]),
 ("MUT_57_function_as_value",          [("R", "l.push(abs(-7));", "  l.push(abs);@@")]),
 ("MUT_58_nil_to_int_param",           [("R", "l.push(5);", "  l.push(nil);@@")]),
 ("MUT_59_int_plus_class",             [("R", "PrintInt(l.sum() + l.contains(5));", "  PrintInt(l.sum() + l.head);@@")]),
 ("MUT_60_string_to_int_param",        [("R", "st.init(MAX);", "  st.init(greeting);@@")]),
 ("MUT_61_method_used_as_field",       [("R", "if (st.isEmpty() = 0)", "  if (st.pop) { PrintInt(1); }@@")]),
 ("MUT_62_and_with_string",            [("R", "if (st.isEmpty() = 0)", '  if (st.isEmpty() and "x") { PrintInt(1); }@@')]),
 ("MUT_63_method_call_on_int",         [("R", "st.push(max2(1, 2));", "  MAX.push(1);@@")]),
 ("MUT_64_matrix_into_intarray",       [("R", "Matrix m := identity(3);", "  IntArray m := identity(3);@@")]),
 ("MUT_65_row_plus_int",               [("R", "PrintInt(m[1][1] + m[0][2]);", "  PrintInt(m[1] + m[0][2]);@@")]),
 ("MUT_66_negative_subscript_2d",      [("R", "PrintInt(m[1][1] + m[0][2]);", "  PrintInt(m[1][-1] + m[0][2]);@@")]),
 ("MUT_67_new_string_size_zero",       [("R", "StrArray words := new string[2];", "  StrArray words := new string[0];@@")]),
 ("MUT_68_args_swapped",               [("R", 'words[1] := repeat("ab", 3);', '  words[1] := repeat(3, "ab");@@')]),
 ("MUT_69_father_into_son",            [("R", "Rect back := sq;", "  Square back := r;@@")]),
 ("MUT_70_class_eq_array",             [("R", "int same := s = back;", "  int same := s = words;@@")]),
 ("MUT_71_string_gets_comparison",     [("R", "int none := s = nil;", "  string none := s = nil;@@")]),
 ("MUT_72_assign_to_function",         [("A", "List l := new List;", "  abs := 3;@@")]),
 # --- mutants that must STAY OK (name resolution and overriding in a big program)
 ("MUTOK_01_global_named_like_method",  [("A", 'string greeting := "hello";', "int area;")]),
 ("MUTOK_02_global_func_named_like_method", [("A", 'string greeting := "hello";', 'string describe() { return "g"; }')]),
 ("MUTOK_03_global_string_w_vs_inherited_int_w", [("A", 'string greeting := "hello";', 'string w := "g";')]),
 ("MUTOK_04_override_in_grandson",      [("A", "int side() { return w; }", "  void resize(int a, int b) { w := a; h := a; }")]),
 ("MUTOK_05_override_bigger_same_sig",  [("A", "int side() { return w; }", "  int bigger(Shape other) { return 0; }")]),
 ("MUTOK_06_father_var_gets_array_elem",[("A", "arr[3] := nil;", "  Shape tmp := arr[1];")]),
 ("MUTOK_07_shadow_in_nested_block",    [("A", "    while (j < n) {", "      string i := \"shadow\";"),
                                         ("R", "if (i = j) {", "      if (1) { m[0][j] := 1; } else { m[0][j] := 0; }")]),
 ("MUTOK_08_nil_compare_both_sides",    [("A", "int none := s = nil;", "  int none2 := nil = s;")]),
 # --- mutants where the error is NOT on the edited line
 ("MUTLINE_01_global_string_w_breaks_circle",
                                        [("A", 'string greeting := "hello";', 'string w := "g";'),
                                         ("R", "int area() { return 3 * r * r; }", "  int area() { return w; }@@")]),
 ("MUTLINE_02_class_name_taken_by_global",
                                        [("A", 'string greeting := "hello";', "int Stack;"),
                                         ("M", "class Stack {", None)]),
]

# ---------------------------------------------------------------------------
# PART C: extra edge cases (same "### NAME [FLAGS]" format as ex3_tester.py)
# ---------------------------------------------------------------------------
EXTRA = r"""
### X_01_keywords_as_identifier_prefixes_ok
int classy := 1;
int newer := 2;
int ifx := 3;
int whilex := 4;
int returned := 5;
string nilly := "n";
int arrayx := 6;
int extendsA := 7;
int voidy := 8;
int intx := 9;
string stringy := "s";
int elsewhere := 10;
### X_02_case_sensitive_type
Int x;@@
### X_03_case_sensitive_names_ok
int abc := 1;
int ABC := 2;
int Abc := abc + ABC;
### X_04_mutual_class_reference
class A { B b; }@@
class B { A a; }
### X_05_method_uses_class_defined_later
class A {
  void f() {
    B b := nil;@@
  }
}
class B { int x; }
### X_06_method_calls_function_defined_later
class A {
  void f() {
    g();@@
  }
}
void g() { PrintInt(1); }
### X_07_method_uses_global_defined_later
class A {
  int f() {
    return g;@@
  }
}
int g := 5;
### X_08_override_same_array_param_ok
array IA = int[];
class F { int f(IA a) { return 1; } }
class S extends F { int f(IA b) { return 2; } }
### X_09_override_other_array_param
array IA = int[];
array IB = int[];
class F { int f(IA a) { return 1; } }
class S extends F {
  int f(IB b) { return 2; }@@
}
### X_10_override_other_array_return
array IA = int[];
array IB = int[];
class F { IA f() { return nil; } }
class S extends F {
  IB f() { return nil; }@@
}
### X_11_father_field_after_method_used_by_son_ok
class F {
  int get() { return 1; }
  int late;
}
class S extends F {
  int g() { return late + get(); }
}
### X_12_six_level_chain_ok
class L1 { int a; void hi() { PrintInt(a); } }
class L2 extends L1 { int b; }
class L3 extends L2 { int c; }
class L4 extends L3 { int d; }
class L5 extends L4 { int e; }
class L6 extends L5 { int f; }
void main() {
  L1 x := new L6;
  L6 y := new L6;
  y.hi();
  y.a := y.f;
  int same := x = y;
}
### X_13_six_level_chain_bad_override
class L1 { int a; void hi() { PrintInt(a); } }
class L2 extends L1 { int b; }
class L3 extends L2 { int c; }
class L4 extends L3 { int d; }
class L5 extends L4 {
  void hi(int k) { PrintInt(k); }@@
}
### X_14_six_level_chain_top_into_bottom
class L1 { int a; }
class L2 extends L1 { int b; }
class L3 extends L2 { int c; }
void main() {
  L3 x := new L1;@@
}
### X_15_global_new_objects_and_arrays_ok
class A { int x; }
array As = A[];
A a := new A;
As list := new A[3];
### X_16_2d_array_of_objects_ok
class Cell { int v; }
array Row = Cell[];
array Grid = Row[];
void main() {
  Grid g := new Row[2];
  g[0] := new Cell[2];
  g[0][1] := new Cell;
  g[0][1].v := 5;
  PrintInt(g[0][1].v);
}
### X_17_array_elem_method_wrong_args
class A { void m(int x) { PrintInt(x); } }
array As = A[];
void main() {
  As as := new A[2];
  as[0].m("s");@@
}
### X_18_logic_combination_ok
int x := (1 < 2) and (3 > 2) or (4 = 4);
### X_19_div_zero_in_global_init
int x := 5 / 0;@@
### X_20_zero_divided_ok
int x := 0 / 5;
### X_21_max_sizes_ok
array A = int[];
void main() {
  A a := new int[32767];
  a[32767] := 1;
}
### X_22_tabs_ok
int	x	:=	5;
	string	s	:=	"a";
### X_23_comments_inside_class_ok
class A {
  // a field
  int x;
  /* a method * with / chars */
  int get() { return x; }
  /* multi
     line */
}
### X_24_comment_like_inside_block_comment_ok
/* /* still one comment */
int x := 1;
### X_25_method_call_on_field_chain_ok
class C { int m(int k) { return k; } }
class B { C c; }
class A { B b; }
void main() {
  A a := new A;
  PrintInt(a.b.c.m(1));
}
### X_26_while_void_condition
void f() { return; }
void main() {
  while (f()) { PrintInt(1); }@@
}
### X_27_assign_to_param_ok
int f(int x) {
  x := x + 1;
  return x;
}
### X_28_field_init_uses_later_field
class A {
  int a := b;@@
  int b := 1;
}
### X_29_field_init_calls_global_function  [AMB]
int g() { return 1; }
class A {
  int a := g();
}
### X_30_recursion_through_field_ok
class Node {
  Node next;
  int len() {
    if (next = nil) { return 1; }
    return 1 + next.len();
  }
}
### X_31_method_calls_later_method_via_field
class Node {
  Node next;
  int a() { return next.b(); }@@
  int b() { return 1; }
}
### X_32_same_member_names_unrelated_classes_ok
class A { int x; int f(int k) { return k; } }
class B { string x; string f(string s) { return s; } }
### X_33_string_concat_equality_ok
int x := "a" + "b" = "ab";
### X_34_nil_to_matrix_param_ok
array IA = int[];
array M = IA[];
int f(M m) { return 1; }
int x := f(nil);
### X_35_var_type_array_defined_later
IA a := nil;@@
array IA = int[];
### X_36_param_named_like_class  [AMB]
class A { int x; }
void f(int A) { PrintInt(A); }
### X_37_field_of_array_elem_of_field_ok
array IA = int[];
class S { IA data; }
void main() {
  S st := new S;
  st.data := new int[3];
  st.data[0] := 5;
}
### X_38_unary_minus_on_variable_is_syntax_error
int y := 2;
int x := -y;@@
### X_39_else_without_braces_is_syntax_error
void main() {
  if (1) { PrintInt(1); } else PrintInt(2);@@
}
### X_40_div_by_minus_zero  [AMB]
int x := 8 / -0;@@
### X_41_string_field_compare_ok
class P { string name; }
int same(P a, P b) { return a.name = b.name; }
### X_42_assign_method_result_to_father_var_ok
class F { int f; }
class S extends F { S self() { return nil; } }
void main() {
  S s := new S;
  F f := s.self();
  if (f = s.self()) { PrintInt(1); }
}
"""


def apply_mutant(edits):
    lines = list(BASE)
    for op, anchor, text in edits:
        idx = [i for i, l in enumerate(lines) if anchor in l]
        if len(idx) != 1:
            sys.exit("internal error: anchor %r matches %d lines" % (anchor, len(idx)))
        i = idx[0]
        if op == "R":
            lines[i] = text
        elif op == "A":
            lines.insert(i + 1, text)
        elif op == "B":
            lines.insert(i, text)
        elif op == "M":
            lines[i] = lines[i] + "@@"
    return lines


def finish(name, lines, lex=False, amb=False):
    lines = list(lines)
    err = None
    for i, l in enumerate(lines, 1):
        if l.endswith("@@"):
            err = err or i
            lines[i - 1] = l[:-2].rstrip()
    expect = "ERROR" if lex else ("ERROR(%d)" % err if err else "OK")
    return (name, "\n".join(lines) + "\n", expect, amb)


def build_cases():
    cases = [finish("BASE_00_big_program_ok", BASE)]
    for name, edits in MUTANTS:
        cases.append(finish(name, apply_mutant(edits)))
    cur = None
    for line in EXTRA.split("\n"):
        mh = re.match(r"^### (\S+)(?:\s+\[([A-Z ]+)\])?\s*$", line)
        if mh:
            cur = [mh.group(1), (mh.group(2) or "").split(), []]
            cases.append(cur)
        elif isinstance(cur, list):
            cur[2].append(line)
    out = []
    for c in cases:
        if isinstance(c, list):
            name, flags, lines = c
            while lines and lines[-1] == "":
                lines.pop()
            c = finish(name, lines, "LEX" in flags, "AMB" in flags)
        out.append(c)
    return out


def run(ex3, cases, verbose):
    jar = os.path.join(ex3, "SEMANT")
    if not os.path.isfile(jar):
        sys.exit("SEMANT not found in %s - run make first" % ex3)
    tmp = tempfile.mkdtemp()
    fails, infos, passed = [], [], 0
    for name, text, expect, amb in cases:
        src, out = os.path.join(tmp, name + ".txt"), os.path.join(tmp, name + ".out")
        with open(src, "w", newline="") as f:
            f.write(text)
        try:
            p = subprocess.run(["java", "-jar", jar, src, out], cwd=ex3,
                               stdout=subprocess.DEVNULL, stderr=subprocess.PIPE, timeout=10)
            rc, err = p.returncode, p.stderr.decode(errors="replace")
        except subprocess.TimeoutExpired:
            rc, err = "TIMEOUT", ""
        got = open(out).read() if os.path.exists(out) else "<no file>"
        if rc == 0 and got == expect:
            passed += 1
            continue
        why = "got %-12r expected %r" % (got if got else "<empty>", expect)
        if rc != 0:
            why += "  [exit=%s]" % rc
        if got == "" and rc == 0:
            why += "  [empty output: a Java exception was swallowed]"
        (infos if amb else fails).append((name, why, text, err))
    for tag, lst in (("FAIL", fails), ("INFO", infos)):
        for name, why, text, err in lst:
            print("%s  %-46s %s" % (tag, name, why))
            if verbose:
                for i, l in enumerate(text.splitlines(), 1):
                    print("        %3d | %s" % (i, l))
                for l in [l for l in err.splitlines() if "Picked up" not in l][:4]:
                    print("        !! " + l)
    print("\nPASSED %d / %d   FAILED %d   INFO(ambiguous) %d" % (passed, len(cases), len(fails), len(infos)))
    return 1 if fails else 0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("ex3")
    ap.add_argument("-k", default="")
    ap.add_argument("-v", action="store_true")
    ap.add_argument("--dump")
    a = ap.parse_args()
    cases = [c for c in build_cases() if a.k in c[0]]
    if a.dump:
        os.makedirs(a.dump, exist_ok=True)
        for name, text, expect, amb in cases:
            with open(os.path.join(a.dump, name + ".txt"), "w") as f:
                f.write(text)
            with open(os.path.join(a.dump, name + "_Expected_Output.txt"), "w") as f:
                f.write(expect)
        print("wrote %d cases to %s" % (len(cases), a.dump))
        return 0
    return run(os.path.abspath(a.ex3), cases, a.v)


if __name__ == "__main__":
    sys.exit(main())