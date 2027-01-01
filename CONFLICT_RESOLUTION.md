# Revision conflicts

The client submits the last acknowledged server revision, independent of device time. An operation UUID and request digest prevent double application. Server batches can contain both receipts and conflicts. Room leaves the pending request intact on failure. Retry replays the same receipts.

For a task or note conflict, the user may explicitly preserve both versions. Android checkpoints local records, duplicates disputed local content under a distinct title, applies the server revision or tombstone, then sends the copy under a new identity. A locally deleted row edited remotely can return. Web keeps the editor open and offers a distinct copy. A shared link is never reassigned to a copy.

Same-title first merges, unsupported category edits and malformed data can stop reconciliation. Never discard the outbox to silence an error. No automatic cross-account rebinding. Multi-page conflict recovery with media still requires fault injection before activation.
