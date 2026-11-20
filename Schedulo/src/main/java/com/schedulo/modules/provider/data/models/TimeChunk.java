package com.schedulo.modules.provider.data.models;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TimeChunk {
    private int chunkDuration;

    public TimeChunk(){}

    public TimeChunk(@NotBlank(message = "Duration is required") int chunkDuration) {
        this.chunkDuration = chunkDuration;
    }
}
