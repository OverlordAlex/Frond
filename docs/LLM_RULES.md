# PlantTracker - LLM Rules & Directions

## Process Rules
1. **Everything documented**: Product in `docs/PRODUCT.md`, standards in `docs/CODING_STANDARDS.md`, LLM rules here.
2. **Extract feedback into rules**: Condense user feedback into rules here. Check rules before and after code generation.
3. **Ask on ambiguity**: If stuck in a loop or facing ambiguity, stop and ask.
4. **Commit after each iteration**: Ensure compilation, meaningful commit message, CHANGELOG entry with LLM-reproducible instructions.
5. **Be concise**: Minimal output.
6. **Modern Android**: Compose, Room, native/well-known libraries.

## Code Rules
- Check all rules before generating code
- Verify compliance after; iterate if violated
- No unnecessary comments
- Functional first, aesthetic second
- Audit all data mutations through repository
