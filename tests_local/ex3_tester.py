#!/usr/bin/env python3
# ex3 tester: runs SEMANT on every case below and compares the output BYTE-FOR-BYTE,
# exactly like self-check.py does (cwd = ex3, 10 s timeout, exit code must be 0).
#
#   python3 ex3_tester.py ../ex3                 all built-in cases
#   python3 ex3_tester.py ../ex3 -k CLS          only cases whose name contains "CLS"
#   python3 ex3_tester.py ../ex3 -v              print the program (with line numbers) of each failure
#   python3 ex3_tester.py ../ex3 --official      ex3/input/*.txt vs ex3/expected_output/
#   python3 ex3_tester.py ../ex3 --dump DIR      write the cases as DIR/NAME.txt + NAME_Expected_Output.txt
#
# Case format (CASES_TEXT below):
#   ### NAME [FLAGS]      starts a case; the program follows on the next lines
#   ...@@                 the line that ends with @@ holds the FIRST error -> expected ERROR(that line)
#                         (the @@ is removed before the program is written); no @@ -> expected OK
#   flags: LEX = expected "ERROR" (lexical error)   AMB = spec is ambiguous, reported as INFO not FAIL
#          CRLF = Windows line endings              NOEOL = no newline at the end of the file
import os, re, sys, subprocess, tempfile, argparse

CASES_TEXT = r"""
### LEX_01_leading_zero  [LEX]
int x := 007;
### LEX_02_int_32768  [LEX]
int x := 32768;
### LEX_03_huge_int  [LEX]
int x := 99999999999;
### LEX_04_bad_char  [LEX]
int x := 5 # 3;
### LEX_05_unclosed_comment  [LEX]
int x := 5;
/* never closed
### LEX_06_digit_in_string  [LEX]
string s := "ab1";
### LEX_07_max_int_ok
int x := 32767;
int y := -32767;
### LEX_08_comments_ok
// line comment (with) [brackets] {braces} ? ! + - * / . ;
int x := 5;
/* block comment
 over several lines */
int y := x;
### SYN_01_syntax_error_line2
int x := 5;
int y := 6 6;@@
int z := 7;
### TYP_01_void_global_var
void x;@@
### TYP_02_void_local_var
void f() {
  void x;@@
}
### TYP_03_void_param
void f(void x) {@@
  PrintInt(1);
}
### TYP_04_void_field
class A {
  void x;@@
}
### TYP_05_array_of_void
array A = void[];@@
### TYP_06_unknown_type
Foo x;@@
### TYP_07_field_type_defined_later
class Edge {
  Vertex u;@@
}
class Vertex {
  int weight;
}
### TYP_08_array_of_class_defined_later
array Arr = A[];@@
class A { int x; }
### TYP_09_array_of_array_ok
array IntArray = int[];
array Mat = IntArray[];
Mat m := nil;
### TYP_10_variable_used_as_type
int x;
x y;@@
### TYP_11_function_used_as_type
void f() { PrintInt(1); }
f y;@@
### TYP_12_new_void_array
array A = int[];
void f() {
  A a := new void[3];@@
}
### TYP_13_new_int_without_size
void f() {
  int x := new int;@@
}
### TYP_14_new_array_type_without_size
array IntArray = int[];
void f() {
  IntArray a := new IntArray;@@
}
### TYP_15_new_undefined_class
class A { int x; }
void f() {
  A a := new B;@@
}
### TYP_16_return_type_defined_later
A f() { return nil; }@@
class A { int x; }
### TYP_17_return_array_ok
array IntArray = int[];
IntArray f() { return nil; }
### TYP_18_global_init_from_global_ok
int x := 5;
int y := x;
### CLS_01_extends_defined_later
class Son extends Father {@@
  int bar;
}
class Father {
  void foo() { PrintInt(8); }
}
### CLS_02_extends_itself
class A extends A {@@
  int x;
}
### CLS_03_extends_array_type
array Arr = int[];
class A extends Arr {@@
  int x;
}
### CLS_04_extends_variable
int v;
class A extends v {@@
  int x;
}
### CLS_05_method_uses_field_defined_later
class UseBeforeDef {
  void foo() { PrintInt(i); }@@
  int i;
}
### CLS_06_method_calls_method_defined_later
class UseBeforeDef {
  void foo() { bar(8); }@@
  void bar(int i) { PrintInt(i); }
}
### CLS_07_method_recursion_ok
class A {
  int f(int n) { return f(n - 1); }
}
### CLS_08_obj_calls_current_method_ok
class A {
  void foo() {
    A o := new A;
    o.foo();
  }
}
### CLS_09_obj_calls_later_method
class A {
  void foo() {
    A o := new A;
    o.bar();@@
  }
  void bar() { PrintInt(1); }
}
### CLS_10_self_typed_field_ok
class Node {
  int v;
  Node next;
}
### CLS_11_duplicate_class
class A { int x; }
class A { int y; }@@
### CLS_12_class_named_like_global_var
int A;
class A { int y; }@@
### CLS_13_class_named_PrintInt
class PrintInt { int y; }@@
### CLS_14_overloading_same_class
class IllegalSameName {
  void foo() { PrintInt(8); }
  void foo(int i) { PrintInt(i); }@@
}
### CLS_15_override_different_return
class Father {
  int foo() { return 8; }
}
class Son extends Father {
  void foo() { PrintInt(8); }@@
}
### CLS_16_override_same_sig_ok
class Father {
  int foo(int i) { return 8; }
}
class Son extends Father {
  int foo(int j) { return j; }
}
### CLS_17_override_subclass_param
class Father {
  int foo(Father f) { return 8; }
}
class Son extends Father {
  int foo(Son s) { return 9; }@@
}
### CLS_18_override_different_param_count
class Father {
  int foo(int a) { return a; }
}
class Son extends Father {
  int foo(int a, int b) { return a; }@@
}
### CLS_19_field_then_method_same_name
class A {
  int foo;
  void foo(int i) { PrintInt(i); }@@
}
### CLS_20_method_then_field_same_name
class A {
  void foo(int i) { PrintInt(i); }
  int foo;@@
}
### CLS_21_field_shadows_inherited_field
class Father { int foo; }
class Son extends Father {
  string foo;@@
}
### CLS_22_method_shadows_inherited_field
class Father { int foo; }
class Son extends Father {
  void foo() { return; }@@
}
### CLS_23_field_shadows_inherited_method
class Father {
  void foo() { return; }
}
class Son extends Father {
  int foo;@@
}
### CLS_24_field_shadows_grandfather_field
class G { int foo; }
class F extends G { int bar; }
class S extends F {
  int foo;@@
}
### CLS_25_grandson_overrides_grandfather_ok
class G { void run(int x) { PrintInt(x); } }
class F extends G { int bar; }
class S extends F { void run(int y) { PrintInt(y + 1); } }
### CLS_26_grandson_overrides_grandfather_bad
class G { void run(int x) { PrintInt(x); } }
class F extends G { int bar; }
class S extends F {
  void run(string y) { PrintString(y); }@@
}
### CLS_27_inherited_field_via_son_ok
class Father { int x; }
class Son extends Father { int y; }
void main() {
  Son s := new Son;
  s.x := 5;
}
### CLS_28_son_field_via_father_var
class Father { int x; }
class Son extends Father { int y; }
void main() {
  Father f := new Son;
  f.y := 5;@@
}
### CLS_29_grandfather_method_on_son_ok
class G { void hi() { PrintInt(1); } }
class F extends G { int a; }
class S extends F { int b; }
void main() {
  S s := new S;
  s.hi();
}
### CLS_30_field_access_on_int
void main() {
  int x := 5;
  x.y := 3;@@
}
### CLS_31_field_access_on_array
array A = int[];
void main() {
  A a := new int[3];
  PrintInt(a.len);@@
}
### CLS_32_method_name_as_field
class A { int foo() { return 1; } }
void main() {
  A a := new A;
  int x := a.foo;@@
}
### CLS_33_field_called_as_method
class A { int foo; }
void main() {
  A a := new A;
  a.foo();@@
}
### CLS_34_method_wrong_arg_type
class A { void m(int x) { PrintInt(x); } }
void main() {
  A a := new A;
  a.m("s");@@
}
### CLS_35_method_wrong_arg_count
class A { void m(int x) { PrintInt(x); } }
void main() {
  A a := new A;
  a.m(1, 2);@@
}
### CLS_36_field_named_like_global_ok
string myvar := "ab";
class Father {
  Father myvar := nil;
  void foo() {
    int myvar := 100;
    PrintInt(myvar);
  }
}
### CLS_37_local_shadows_field_ok
class A {
  string x;
  void f() {
    int x := 5;
    PrintInt(x);
  }
}
### CLS_38_method_named_like_global_func_ok
int foo(string s) { return 800; }
class Father {
  string foo(string s) { return s; }
  void Print() { PrintString(foo("Jerry")); }
}
### CLS_39_unqualified_call_resolves_to_method_ok
string foo(string s) { return s; }
class A {
  int foo(int x) { return x; }
  void g() { int y := foo(5); }
}
### CLS_40_father_field_beats_global
int z := 5;
class Father { string z; }
class Son extends Father {
  void m() { int y := z; }@@
}
### CLS_41_father_field_beats_global_ok
string z := "a";
class Father { int z; }
class Son extends Father {
  void m() { int y := z; }
}
### CLS_42_unqualified_inherited_method_ok
class Father { int get() { return 1; } }
class Son extends Father {
  int twice() { return get() + get(); }
}
### CLS_43_unqualified_inherited_field_ok
class Father { int x; }
class Son extends Father {
  void inc() { x := x + 1; }
}
### CLS_44_son_local_named_like_inherited_field_ok
class Father { int x; }
class Son extends Father {
  void m() { string x := "s"; PrintString(x); }
}
### CLS_45_global_function_calls_method_unqualified
class A { void m() { PrintInt(1); } }
void main() {
  m();@@
}
### CLS_46_field_init_nil_ok_and_int_nil_bad
class A {
  A next := nil;
  int x := nil;@@
}
### CLS_47_field_chain_ok
class C { int v; }
class B { C c; }
class A { B b; }
void main() {
  A a := new A;
  a.b.c.v := 5;
}
### CLS_48_assign_to_method
class A { int foo() { return 1; } }
void main() {
  A a := new A;
  a.foo := 5;@@
}
### CLS_49_method_param_named_like_field_ok
class A {
  int x;
  void set(int x) { PrintInt(x); }
}
### CLS_50_method_returns_own_class_ok
class A {
  int v;
  A make() { A a := new A; return a; }
}
### CLS_51_method_name_same_as_class_field_of_father_via_grandfather
class G { int foo; }
class F extends G { int bar; }
class S extends F {
  int foo() { return 1; }@@
}
### SUB_01_father_gets_son_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }
void m() { F x := new S; }
### SUB_02_son_gets_father
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }
void m() { S x := new F; }@@
### SUB_03_grandfather_gets_grandson_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }
void m() { G x := new S; }
### SUB_04_son_gets_father_var
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void m() {
  F f := new F;
  S s := f;@@
}
### SUB_05_pass_son_to_father_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void foo(F f) { PrintInt(f.f); }
void main() { S s := new S; foo(s); }
### SUB_06_pass_father_to_son
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void foo(S s) { PrintInt(s.s); }
void main() {
  F f := new F;
  foo(f);@@
}
### SUB_07_pass_nil_to_class_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void foo(F f) { PrintInt(f.f); }
void main() { foo(nil); }
### SUB_08_pass_nil_to_int
void foo(int i) { PrintInt(i); }
void main() {
  foo(nil);@@
}
### SUB_09_return_son_from_father_func_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

F make() { S s := new S; return s; }
### SUB_10_return_father_from_son_func
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

S make() {
  F f := new F;
  return f;@@
}
### SUB_11_return_nil_from_class_func_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }
F make() { return nil; }
### SUB_12_compare_father_son_both_ways_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void m() {
  F f := new F;
  S s := new S;
  int a := f = s;
  int b := s = f;
}
### SUB_13_compare_siblings
class P { int p; }
class A extends P { int a; }
class B extends P { int b; }
void m() {
  A a := new A;
  B b := new B;
  int r := a = b;@@
}
### SUB_14_compare_unrelated
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void m() {
  F f := new F;
  Other o := new Other;
  int r := f = o;@@
}
### SUB_15_compare_class_with_array
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

array Arr = int[];
void m() {
  F f := new F;
  Arr a := new int[2];
  int r := f = a;@@
}
### SUB_16_compare_grandfather_grandson_ok
class G { int g; }
class F extends G { int f; }
class S extends F { int s; }
class Other { int o; }

void m() {
  G g := new G;
  S s := new S;
  int r := g = s;
}
### SUB_17_assign_siblings
class P { int p; }
class A extends P { int a; }
class B extends P { int b; }
void m() {
  A a := new B;@@
}
### ARR_01_distinct_types_param
array gradesArray = int[];
array IDsArray = int[];
void F(IDsArray ids) { PrintInt(ids[6]); }
void main() {
  IDsArray ids := new int[8];
  gradesArray grades := new int[8];
  F(grades);@@
}
### ARR_02_distinct_types_assign
array gradesArray = int[];
array IDsArray = int[];
IDsArray i := new int[8];
gradesArray g := new int[8];
void foo() { i := g; }@@
### ARR_03_distinct_types_equality
array gradesArray = int[];
array IDsArray = int[];
IDsArray i := new int[8];
gradesArray g := new int[8];
int j := i = g;@@
### ARR_04_new_int_fits_both_ok
array A1 = int[];
array A2 = int[];
void m() {
  A1 a := new int[3];
  A2 b := new int[3];
  a := new int[4];
}
### ARR_05_new_string_into_int_array
array IntArray = int[];
void m() {
  IntArray a := new string[5];@@
}
### ARR_06_new_son_array_into_father_array
class F { int f; }
class S extends F { int s; }
array FArr = F[];
void m() {
  FArr a := new S[5];@@
}
### ARR_07_son_into_father_array_element_ok
class F { int f; }
class S extends F { int s; }
array FArr = F[];
void m() {
  FArr a := new F[5];
  a[0] := new S;
}
### ARR_08_new_size_zero
array A = int[];
void m() {
  A a := new int[0];@@
}
### ARR_09_new_size_negative
array A = int[];
void m() {
  A a := new int[-3];@@
}
### ARR_10_new_size_one_ok
array A = int[];
void m() { A a := new int[1]; }
### ARR_11_new_size_variable_ok
array A = int[];
void m() {
  int x := 0;
  A a := new int[x];
}
### ARR_12_new_size_string
array A = int[];
void m() {
  A a := new int["a"];@@
}
### ARR_13_new_size_nil
array A = int[];
void m() {
  A a := new int[nil];@@
}
### ARR_14_subscript_negative_const
array A = int[];
void m() {
  A a := new int[3];
  a[-1] := 5;@@
}
### ARR_15_subscript_zero_ok
array A = int[];
void m() {
  A a := new int[3];
  a[0] := 5;
}
### ARR_16_subscript_string
array A = int[];
void m() {
  A a := new int[3];
  a["s"] := 5;@@
}
### ARR_17_subscript_negative_var_ok
array A = int[];
void m() {
  A a := new int[3];
  int i := -1;
  a[i] := 5;
}
### ARR_18_subscript_on_int
void m() {
  int x := 5;
  x[0] := 1;@@
}
### ARR_19_array_into_int
array A = int[];
void m() {
  A a := new int[3];
  int x := a;@@
}
### ARR_20_nil_to_array_param_ok
array IntArray = int[];
void F(IntArray A) { PrintInt(A[8]); }
void main() { F(nil); }
### ARR_21_array_nil_assign_and_compare_ok
array A = int[];
void m() {
  A a := nil;
  a := nil;
  int r := a = nil;
  int q := nil = a;
}
### ARR_22_matrix_ok
array IntArray = int[];
array Mat = IntArray[];
void m() {
  Mat mm := new IntArray[3];
  mm[0] := new int[3];
  mm[0][1] := 5;
}
### ARR_23_matrix_row_wrong_elem
array IntArray = int[];
array Mat = IntArray[];
void m() {
  Mat mm := new IntArray[3];
  mm[0] := new string[3];@@
}
### ARR_24_array_of_objects_ok
class P { int age; }
array Ps = P[];
void m() {
  Ps ps := new P[4];
  ps[0] := new P;
  ps[0].age := 5;
}
### ARR_25_element_wrong_type
array A = int[];
void m() {
  A a := new int[3];
  a[0] := "s";@@
}
### ARR_26_new_size_paren_zero
array A = int[];
void m() {
  A a := new int[(0)];@@
}
### ARR_27_new_size_const_expr_zero
array A = int[];
void m() {
  A a := new int[1-1];
}
### ARR_28_subscript_const_expr_negative
array A = int[];
void m() {
  A a := new int[3];
  a[0-1] := 5;
}
### ARR_29_matrix_into_intarray
array IntArray = int[];
array Mat = IntArray[];
void m() {
  Mat mm := new IntArray[3];
  IntArray r := mm;@@
}
### ARR_30_new_wrong_element_level
array IntArray = int[];
void m() {
  IntArray a := new IntArray[2];@@
}
### ARR_31_return_other_array_type
array A1 = int[];
array A2 = int[];
A1 f() {
  A2 b := new int[2];
  return b;@@
}
### ARR_32_subscript_result_type_ok
array S = string[];
void m() {
  S s := new string[2];
  s[0] := "a";
  PrintString(s[0] + s[1]);
}
### ASG_01_int_gets_string
void m() { int x := "a"; }@@
### ASG_02_string_gets_int
void m() { string s := 5; }@@
### ASG_03_int_gets_nil
int x := nil;@@
### ASG_04_string_gets_nil
string s := nil;@@
### ASG_05_undefined_var
void m() {
  y := 5;@@
}
### ASG_06_assign_to_function
void f() { PrintInt(1); }
void m() {
  f := 5;@@
}
### ASG_07_assign_to_class_name
class A { int x; }
void m() {
  A := nil;@@
}
### ASG_08_void_call_into_local_init
void f() { PrintInt(1); }
void m() {
  int x := f();@@
}
### ASG_09_void_call_into_assign
void f() { PrintInt(1); }
void m() {
  int x;
  x := f();@@
}
### ASG_10_void_call_into_global_init
void f() { PrintInt(1); }
int x := f();@@
### ASG_11_string_concat_ok
void m() { string s := "a" + "b"; }
### ASG_12_class_gets_int
class A { int x; }
void m() {
  A a := 5;@@
}
### ASG_13_class_gets_array
class A { int x; }
array Arr = int[];
void m() {
  Arr r := new int[2];
  A a := r;@@
}
### ASG_14_array_gets_class
class A { int x; }
array Arr = int[];
void m() {
  A a := new A;
  Arr r := a;@@
}
### ASG_15_int_gets_comparison_ok
void m() { int x := "a" = "b"; int y := 3 < 4; }
### ASG_16_father_gets_nil_global_ok
class Father { int i; }
Father f := nil;
### ASG_17_init_uses_itself
void m() {
  int x := x;@@
}
### BIN_01_int_plus_int_ok
int x := 1 + 2;
### BIN_02_str_plus_str_ok
string s := "a" + "b";
### BIN_03_int_plus_str
int x := 1 + "a";@@
### BIN_04_str_minus_str
string s := "a" - "b";@@
### BIN_05_str_times_str
string s := "a" * "b";@@
### BIN_06_str_lt_str
class Father { string s1; string s2; }
void foo(Father f) {
  int i := f.s1 < f.s2;@@
}
### BIN_07_str_div_str
string s := "a" / "b";@@
### BIN_08_str_gt_str
int x := "a" > "b";@@
### BIN_09_and_or_ints_ok
int x := 1 and 0;
int y := 1 or 0;
### BIN_10_and_strings
int x := "a" and "b";@@
### BIN_11_div_by_zero_in_method
class Father {
  int foo() { return 8/0; }@@
}
### BIN_12_div_by_paren_zero
void m() {
  int x := 8 / (0);@@
}
### BIN_13_div_by_var_ok
void m() {
  int z := 0;
  int x := 8 / z;
}
### BIN_14_div_by_zero_nested
void m() {
  int y := 3;
  int x := (y + 1) / 0;@@
}
### BIN_15_concat_into_int
int x := "a" + "b";@@
### BIN_16_string_equality_into_int_ok
string s1;
string s2 := "abc";
int i := s1 = s2;
### BIN_17_return_string_equality_ok
int Check(string s) {
  return s = "abc";
}
### BIN_18_class_nil_both_sides_ok
class Father { int i; int j; }
int Check(Father f) {
  if (f = nil) { return 800; }
  if (nil = f) { return 801; }
  return 774;
}
### BIN_19_int_eq_nil
int x := 5 = nil;@@
### BIN_20_string_eq_nil
int x := "a" = nil;@@
### BIN_21_int_eq_string
int x := 5 = "a";@@
### BIN_22_same_array_eq_ok
array A = int[];
void m() {
  A a := new int[2];
  A b := new int[2];
  int r := a = b;
}
### BIN_23_class_plus_class
class A { int x; }
void m() {
  A a := new A;
  A b := new A;
  int r := a + b;@@
}
### BIN_24_void_call_in_binop
void m() {
  int x := PrintInt(1) + 1;@@
}
### BIN_25_nested_arith_ok
int x := (1 + 2) * (3 - 4) / 5 - -6;
### BIN_26_string_lt_int
int x := "a" < 3;@@
### BIN_27_nil_eq_nil
int x := nil = nil;
### BIN_28_minus_negative_literal_ok
int x := 5 - -5;
### CTL_01_if_int_ok
void m() { if (1) { PrintInt(1); } }
### CTL_02_if_string
void m() {
  if ("a") { PrintInt(1); }@@
}
### CTL_03_while_class
class A { int x; }
void m() {
  A a := new A;
  while (a) { PrintInt(1); }@@
}
### CTL_04_if_nil
void m() {
  if (nil) { PrintInt(1); }@@
}
### CTL_05_if_void_call
void m() {
  if (PrintInt(1)) { PrintInt(1); }@@
}
### CTL_06_if_var_not_visible_after
void m() {
  if (1) { int z := 2; }
  z := 3;@@
}
### CTL_07_while_var_not_visible_after
void m() {
  while (0) { int z := 2; }
  PrintInt(z);@@
}
### CTL_08_same_name_in_if_and_else_ok
void m() {
  if (1) { int z := 2; } else { string z := "s"; }
}
### CTL_09_redeclare_in_same_block
void m() {
  if (1) {
    int z := 2;
    int z := 3;@@
  }
}
### CTL_10_shadow_outer_in_block_ok
void m() {
  int i := 0;
  while (i < 3) {
    string i := "s";
    PrintString(i);
  }
}
### CTL_11_then_var_not_visible_in_else
void m() {
  if (1) { int z := 2; }
  else {
    z := 3;@@
  }
}
### CTL_12_error_in_else_body_line
void m() {
  if (1) {
    PrintInt(1);
  }
  else {
    PrintInt(1);
    PrintInt("x");@@
  }
}
### CTL_13_if_array
array A = int[];
void m() {
  A a := new int[2];
  if (a) { PrintInt(1); }@@
}
### CTL_14_while_string_equality_ok
void m() {
  string s := "a";
  while (s = "a") { s := "b"; }
}
### CTL_15_nested_blocks_shadow_ok
void m() {
  int x := 1;
  if (1) {
    string x := "a";
    if (1) { int x := 3; PrintInt(x); }
    PrintString(x);
  }
  PrintInt(x);
}
### FUN_01_void_returns_value
void f() {
  return 5;@@
}
### FUN_02_int_returns_nothing
int f() {
  return;@@
}
### FUN_03_int_returns_string
int f() {
  return "a";@@
}
### FUN_04_int_returns_nil
int f() {
  return nil;@@
}
### FUN_05_class_func_returns_nil_ok
class A { int x; }
A f() { return nil; }
### FUN_06_array_func_returns_nil_ok
array Arr = int[];
Arr f() { return nil; }
### FUN_07_missing_return_path_ok
int f(int x) {
  if (x = 7) {
    return 1;
  }
}
### FUN_08_bad_return_nested
int f(int x) {
  while (x) {
    if (x = 1) {
      return "s";@@
    }
  }
  return 0;
}
### FUN_09_call_undefined
void m() {
  g();@@
}
### FUN_10_call_defined_later
void m() {
  g();@@
}
void g() { PrintInt(1); }
### FUN_11_recursion_ok
int fact(int n) {
  if (n < 2) { return 1; }
  return n * fact(n - 1);
}
### FUN_12_too_many_args
int g(int k) { return k; }
void m() {
  int x := g(1, 2);@@
}
### FUN_13_too_few_args
int g(int a, int b) { return a; }
void m() {
  int x := g(1);@@
}
### FUN_14_wrong_arg_type
int g(int x) { return x + 1; }
int m() {
  string z := "abc";
  return g(z);@@
}
### FUN_15_PrintInt_string
void m() {
  PrintInt("a");@@
}
### FUN_16_PrintString_int
void m() {
  PrintString(5);@@
}
### FUN_17_library_ok
void m() { PrintInt(5); PrintString("s"); }
### FUN_18_global_var_named_PrintInt
int PrintInt;@@
### FUN_19_function_named_PrintString
void PrintString(string s) { PrintInt(1); }@@
### FUN_20_function_named_like_global_var
int f;
void f() { PrintInt(1); }@@
### FUN_21_duplicate_function
void f() { PrintInt(1); }
void f() { PrintInt(2); }@@
### FUN_22_duplicate_param
void f(int a, int a) {@@
  PrintInt(a);
}
### FUN_23_param_shadows_global_ok
int salary := 7800;
void foo(string salary) {
  PrintString(salary);
}
### FUN_24_local_same_as_param
void foo(string salary) {
  int salary := 7800;@@
  PrintString(salary);
}
### FUN_25_param_shadowed_in_inner_block_ok
void foo(string salary) {
  if (1) { int salary := 7800; PrintInt(salary); }
}
### FUN_26_call_variable
void m() {
  int x := 5;
  x();@@
}
### FUN_27_call_class_name
class A { int x; }
void m() {
  A();@@
}
### FUN_28_function_as_value
int g() { return 1; }
void m() {
  int y := g;@@
}
### FUN_29_int_call_as_statement_ok
int g(int x) { return x; }
void m() { g(5); }
### FUN_30_void_empty_return_ok
void m() { return; }
### FUN_31_void_returns_void_call
void g() { PrintInt(1); }
void m() {
  return g();@@
}
### FUN_32_global_init_calls_earlier_func_ok
int g() { return 1; }
int x := g();
### FUN_33_global_init_calls_later_func
int x := g();@@
int g() { return 1; }
### FUN_34_nil_to_string_param
void g(string s) { PrintString(s); }
void m() {
  g(nil);@@
}
### FUN_35_void_call_as_argument
void m() {
  PrintInt(PrintInt(1));@@
}
### FUN_36_return_checked_against_own_function
string a() { return "s"; }
int b() {
  return "s";@@
}
### FUN_37_method_return_checked_against_method
class A {
  string a() { return "s"; }
  int b() {
    return a();@@
  }
}
### FUN_38_uses_global_declared_later
void m() {
  PrintInt(g);@@
}
int g := 5;
### FUN_39_local_shadows_function_then_call
void f() { PrintInt(1); }
void g() {
  int f := 5;
  f();@@
}
### FUN_40_arg_error_line_nested_call
int add(int a, int b) { return a + b; }
void m() {
  PrintInt(add(1, add(2, "x")));@@
}
### SCP_01_duplicate_global_var
int x;
string x;@@
### SCP_02_duplicate_local
void m() {
  int x;
  int x;@@
}
### SCP_03_var_named_like_class
class A { int x; }
int A;@@
### SCP_04_array_named_like_class
class A { int x; }
array A = int[];@@
### SCP_05_var_named_like_array_type
array IntArray = int[];
int IntArray;@@
### SCP_06_global_var_named_like_function
void f() { PrintInt(1); }
int f;@@
### SCP_07_local_shadows_global_ok
int salary := 7800;
void foo() {
  string salary := "six";
}
### SCP_08_global_used_in_function_ok
int g := 5;
void m() { g := g + 1; }
### SCP_09_class_named_like_function
void f() { PrintInt(1); }
class f { int x; }@@
### SCP_10_function_named_like_class
class A { int x; }
void A() { PrintInt(1); }@@
### LINE_01_first_of_two_errors
void m() {
  int a := "x";@@
  int b := 1;
  int c := "y";
}
### LINE_02_after_multiline_comment
/* comment
 comment
 comment */
int x := 5;
string y := x;@@
### LINE_03_last_line_without_newline  [NOEOL]
int x := 5;
string y := x;@@
### LINE_04_crlf_line_endings  [CRLF]
int x := 5;
int y := 6;
string z := x;@@
### LINE_05_error_deep_in_class
class A {
  int x;
  void f() {
    if (1) {
      while (x) {
        x := "s";@@
      }
    }
  }
}
### LINE_06_error_after_valid_class_and_func
class A { int x; }
int f(A a) { return a.x; }
void main() {
  A a := new A;
  PrintInt(f(a));
  PrintInt(f(5));@@
}
### CLS_52_override_covariant_return
class F { F make() { return nil; } }
class S extends F {
  S make() { return nil; }@@
}
### CLS_53_override_with_father_param_ok
class F { int eq(F o) { return 1; } }
class S extends F { int eq(F o) { return 2; } }
### CLS_54_call_inherited_before_own_override_ok
class F { void b() { PrintInt(1); } }
class S extends F {
  void a() { b(); }
  void b() { PrintInt(2); }
}
### CLS_55_field_init_uses_earlier_field  [AMB]
class A {
  int a := 5;
  int b := a;
}
### CLS_56_field_init_new_own_class_ok
class A {
  int v;
  A next := new A;
}
### ARR_33_string_array_elem_nil
array S = string[];
void m() {
  S s := new string[2];
  s[0] := nil;@@
}
### ARR_34_matrix_row_nil_ok
array IntArray = int[];
array Mat = IntArray[];
void m() {
  Mat mm := new IntArray[3];
  mm[0] := nil;
}
### ARR_35_new_size_paren_negative
array A = int[];
void m() {
  A a := new int[(-3)];@@
}
### SCP_11_local_named_like_class_then_used_as_type  [AMB]
class A { int x; }
void f() {
  int A := 5;
  A a := nil;@@
}
### SCP_12_local_named_PrintInt  [AMB]
void f() {
  int PrintInt := 5;
}
### LEX_09_comment_at_eof_without_newline  [NOEOL AMB]
int x := 5;
// end
### LEX_10_comment_with_comma  [LEX]
int x := 5;
// a, b
### LEX_11_empty_string_ok
string s := "";
### LINE_07_syntax_error_beats_earlier_semantic_error
int x := "s";
int y := 1;
int z := 2 2;@@
"""


def parse_cases(text):
    cases, cur = [], None
    for line in text.split("\n"):
        mh = re.match(r"^### (\S+)(?:\s+\[([A-Z ]+)\])?\s*$", line)
        if mh:
            cur = [mh.group(1), (mh.group(2) or "").split(), []]
            cases.append(cur)
        elif cur is not None:
            cur[2].append(line)
    out = []
    for name, flags, lines in cases:
        while lines and lines[-1] == "":
            lines.pop()
        err = None
        for i, l in enumerate(lines, 1):
            if l.endswith("@@"):
                err = err or i
                lines[i - 1] = l[:-2].rstrip()
        expect = "ERROR" if "LEX" in flags else ("ERROR(%d)" % err if err else "OK")
        nl = "\r\n" if "CRLF" in flags else "\n"
        text = nl.join(lines) + ("" if "NOEOL" in flags else nl)
        out.append((name, text, expect, "AMB" in flags))
    return out


def stress_cases():
    # big inputs: the analyzer must not crash (StackOverflowError, timeouts, ...)
    s = [("STRESS_01_3000_statements",
          "void m()\n{\n  int x := 0;\n" + "  x := x + 1;\n" * 3000 + "}\n", "OK"),
         ("STRESS_02_1500_globals", "".join("int g%d := %d;\n" % (i, i) for i in range(1500)), "OK"),
         ("STRESS_03_150_nested_ifs",
          "void m()\n{\n" + "if (1) {\n" * 150 + "PrintInt(1);\n" + "}\n" * 150 + "}\n", "OK"),
         ("STRESS_04_long_expression_2000_terms", "int x := " + " + ".join(["1"] * 2000) + ";\n", "OK"),
         ("STRESS_05_error_at_end_of_big_file",
          "void m()\n{\n  int x := 0;\n" + "  x := x + 1;\n" * 2000 + '  x := "s";\n}\n', "ERROR(2004)")]
    return [(n, t, e, False) for n, t, e in s]


CASES = parse_cases(CASES_TEXT) + stress_cases()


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
            print("%s  %-52s %s" % (tag, name, why))
            if verbose:
                for i, l in enumerate(text.splitlines()[:40], 1):
                    print("        %3d | %s" % (i, l))
                for l in [l for l in err.splitlines() if "Picked up" not in l][:4]:
                    print("        !! " + l)
    print("\nPASSED %d / %d   FAILED %d   INFO(ambiguous) %d" % (passed, len(cases), len(fails), len(infos)))
    return 1 if fails else 0


def official_cases(ex3):
    res = []
    for fn in sorted(os.listdir(os.path.join(ex3, "input"))):
        if not (fn.startswith("TEST_") and fn.endswith(".txt")):
            continue
        exp = os.path.join(ex3, "expected_output", fn[:-4] + "_Expected_Output.txt")
        if not os.path.exists(exp):
            print("SKIP  %s (no %s)" % (fn, os.path.basename(exp)))
            continue
        res.append((fn[:-4], open(os.path.join(ex3, "input", fn), newline="").read(), open(exp).read(), False))
    return res


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("ex3")
    ap.add_argument("-k", default="")
    ap.add_argument("-v", action="store_true")
    ap.add_argument("--official", action="store_true")
    ap.add_argument("--dump")
    a = ap.parse_args()
    ex3 = os.path.abspath(a.ex3)
    cases = official_cases(ex3) if a.official else CASES
    cases = [c for c in cases if a.k in c[0]]
    if a.dump:
        os.makedirs(a.dump, exist_ok=True)
        for name, text, expect, amb in cases:
            with open(os.path.join(a.dump, name + ".txt"), "w", newline="") as f:
                f.write(text)
            with open(os.path.join(a.dump, name + "_Expected_Output.txt"), "w") as f:
                f.write(expect)
        print("wrote %d cases to %s" % (len(cases), a.dump))
        return 0
    return run(ex3, cases, a.v)


if __name__ == "__main__":
    sys.exit(main())