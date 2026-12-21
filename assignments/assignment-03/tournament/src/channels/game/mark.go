// Author: Alessandro Rebosio

package game

// Mark is the content of a cell of the board: either empty, or the mark of
// one of the two players.
//
// The zero value is Empty, so a Board declared without values starts with
// every cell empty.
type Mark int

// The possible contents of a cell. (enum)
const (
	Empty Mark = iota
	X
	O
)

// Other returns the mark of the opponent: O for X and X for O.
// It is used to pass the turn from one player to the other.
// Empty has no opponent, so Other returns Empty for it.
//
// Since X and O are 1 and 2, the opponent is their sum minus m.
func (m Mark) Other() Mark {
	if m == Empty {
		return Empty
	}
	return X + O - m
}

// String returns the mark as it is drawn on the board: "X", "O", or "."
// for an empty cell.
//
// It makes Mark a [fmt.Stringer], so the functions of package fmt print a
// mark as its symbol instead of its number.
func (m Mark) String() string {
	switch m {
	case X:
		return "X"
	case O:
		return "O"
	default:
		return "."
	}
}
