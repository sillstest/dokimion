// Loaded by react-scripts before every test file.
// React Router 7 uses TextEncoder/TextDecoder, which the jsdom version in CRA's Jest 27 lacks.
import { TextEncoder, TextDecoder } from "util";

Object.assign(global, { TextEncoder, TextDecoder });
