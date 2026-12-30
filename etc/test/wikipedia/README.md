# Wikipedia pages for the tests

The unit tests read these pages rather than fetching them from Wikipedia,
so they need no network and do not change when Wikipedia does (an "age 64"
becomes "age 65" on a birthday; articles are reworded).

`opt.test.UnitTest` copies them into `selftest/wikipedia`, which is where
`http get ... from wikipedia` keeps the pages it has fetched: it finds them
there and so does not fetch them.  Nothing outside the tests is changed.

They were fetched on 29 December 2026 and cut down to keep them small:
the lead section and its infobox only (the whole article where the lead is a
single paragraph, and the whole of a disambiguation page), without the
editing attributes (`data-mw`, `id`, `about`, `typeof`, `rel`).

To use a newer page, or to add one: remove the file here and from `selftest/wikipedia`,
run the test so the page is fetched again, copy it back here, and update
the replies the test expects.  A page straight from Wikipedia works as it is;
it is only bigger.
