#!/usr/bin/perl
# Called by check-rules.sh for a Kotlin file of the app: finds what one line cannot show, a function that is too long, a
# declaration without a comment, a block of theme aliases that is not a ladder, a file that is too long. Arguments: the
# file and its version from HEAD. Old code is silent: a function is reported when it is new or has grown, a declaration
# when its line is new, a file when it has just crossed the limit. Prints "line<TAB>message".
use strict;
use warnings;
use utf8;
use open qw(:std :encoding(UTF-8));

use constant { FUNCTION_LINES => 25, COMPOSABLE_LINES => 40, FILE_LINES => 300 };

my ($file, $head) = @ARGV;
my @lines = read_lines($file);
my @old = read_lines($head);
my %is_old = map { $_ => 1 } @old;

my %old_length = map { $_->{key} => $_->{length} } functions(@old);

for my $function (functions(@lines)) {
    my $limit = $function->{is_composable} ? COMPOSABLE_LINES : FUNCTION_LINES;
    my $before = $old_length{ $function->{key} } // 0;
    # All subscriptions of a Logic are seen in one place: code/quality.md § Size and complexity.
    next if $function->{name} eq 'onCreate' && $file =~ /Component\.kt$|Logic\.kt$/;
    next if $function->{length} <= $limit || $function->{length} <= $before;
    report($function->{line}, "$function->{name} has $function->{length} lines, the limit is $limit: name its steps and "
        . "make them functions (code/quality.md § Size and complexity)");
}

report(1, scalar(@lines) . ' lines in the file, the limit is ' . FILE_LINES
    . ': move a block into its own file (code/quality.md § Size and complexity)')
    if @lines > FILE_LINES && @old <= FILE_LINES;

for my $index (0 .. $#lines) {
    next if $is_old{ $lines[$index] } || !is_declaration($lines[$index]);
    next if has_comment($index) || is_preview($index);
    report($index + 1, 'no comment: what it is and what it is needed for (code/code-style.md § Plain code)');
}

my $start = 0;
while ($start < @lines) {
    my $end = $start;
    $end++ while $end < @lines && $lines[$end] =~ /^\s+val app\w+ = AppTheme\.\w+$/;
    if ($end - $start > 1) {
        my @block = @lines[$start .. $end - 1];
        my @ladder = sort { length($a) <=> length($b) || $a cmp $b } @block;
        report($start + 1, 'theme aliases go as a ladder, from the shortest line to the longest '
            . '(code/code-style.md § Formatting)')
            if "@block" ne "@ladder" && grep { !$is_old{$_} } @block;
    }
    $start = $end > $start ? $end : $start + 1;
}

sub report { print "$_[0]\t$_[1]\n" }

sub read_lines {
    my ($path) = @_;
    open(my $handle, '<', $path) or return ();
    chomp(my @content = <$handle>);
    return @content;
}

# Functions with a body in braces; the length is counted without empty lines and comments.
sub functions {
    my @source = @_;
    my @found;
    for my $index (0 .. $#source) {
        next unless $source[$index] =~ /^(\s*)(?:(?:private|internal|public|protected|override|open|suspend|inline|operator|infix|tailrec|actual) )*fun (?:<[^>]*> )?([^(]*)\(/;
        my ($indent, $name) = ($1, $2);
        my $body = $index;
        $body++ while $body < $#source && $source[$body] !~ /\{\s*$/ && $source[$body] !~ /^\s*$/;
        next unless $source[$body] =~ /\{\s*$/;
        my $end = $body + 1;
        $end++ while $end < @source && $source[$end] !~ /^\Q$indent\E\}/;
        my $length = grep { /\S/ && !m{^\s*(?://|\*|/\*)} } @source[$body + 1 .. min($end - 1, $#source)];
        my $is_composable = grep { /^\s*\@Composable\b/ } @source[max(0, $index - 4) .. $index];
        push @found, { key => "$indent$name", name => $name, line => $index + 1, length => $length,
            is_composable => $is_composable };
    }
    return @found;
}

# Classes, functions and properties of a class or a file. A local val is deeper than four spaces; an override takes the
# comment of its interface.
sub is_declaration {
    my ($line) = @_;
    return 0 if $line =~ /\boverride\b/ || $line =~ /\bcompanion object\b/;
    return $line =~ /^(?: {4})?(?:(?:private|internal|public|protected|abstract|open|sealed|data|enum|value|suspend|inline|operator|infix|tailrec|expect|actual|const|lateinit|fun) )*(?:class|interface|object|fun) [\w<]/
        || $line =~ /^(?:(?: {4})?(?:(?:private|internal|public|protected|abstract|open|const|lateinit) )+)(?:val|var) \w/;
}

# The comment stands above the declaration, annotations may lie between them.
sub has_comment {
    my ($index) = @_;
    my $above = $index - 1;
    $above-- while $above >= 0 && $lines[$above] =~ /^\s*\@/;
    # A property from the constructor is told of in the comment of its class.
    return 1 if $lines[$index] =~ /,\s*$/ || ($index < $#lines && $lines[$index + 1] =~ /^\)/);
    return $above >= 0 && $lines[$above] =~ m{\*/\s*$|^\s*//};
}

sub is_preview {
    my ($index) = @_;
    return scalar grep { /^\s*\@Preview\b/ } @lines[max(0, $index - 4) .. $index];
}

sub min { $_[0] < $_[1] ? $_[0] : $_[1] }
sub max { $_[0] > $_[1] ? $_[0] : $_[1] }