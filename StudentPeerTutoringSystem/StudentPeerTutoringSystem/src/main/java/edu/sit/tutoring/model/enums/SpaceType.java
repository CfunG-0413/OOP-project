package edu.sit.tutoring.model.enums;

/**
 * Physical kind of a study space. The admin picks one when registering a space (FR-12);
 * the matching rule later uses it to prefer a quiet huddle space for a pair.
 */
public enum SpaceType {
    CLASSROOM,
    HUDDLE_SPACE,
    SPACE,
    NOTHING
}
